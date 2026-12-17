package se.svent.tasting.collection;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import se.svent.tasting.collection.CollectionAnswer.FoundPlace;
import se.svent.tasting.collection.CollectionFinderService.FoundPlaces;
import se.svent.tasting.wine.SourceLinks;

import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

// reads and saves the lists and the places in them
@Service
public class CollectionService {

    private static final Logger log = LoggerFactory.getLogger(CollectionService.class);

    // one list for the overview, places is how many kept places it has
    public record CollectionSummary(String slug, String name, String description, int places) {
    }

    // one place in a list, latitude and longitude are only there when we found it on our map
    public record CollectionPlace(long id, String name, String address, String note, String sourceUrl,
                                  String site, LocalDate sourceDate, String status,
                                  String placeId, Double latitude, Double longitude) {
    }

    // a list with its places
    public record CollectionPage(String slug, String name, String description, List<CollectionPlace> places) {
    }

    // what the admin needs to start a search
    public record SearchTarget(long id, String hint) {
    }

    private final JdbcTemplate jdbc;

    public CollectionService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // every list with how many kept places it has
    public List<CollectionSummary> all() {
        return jdbc.query("""
                SELECT c.slug, c.name, c.description,
                       count(cp.id) FILTER (WHERE cp.status = 'KEPT') AS places
                FROM collection c
                LEFT JOIN collection_place cp ON cp.collection_id = c.id
                GROUP BY c.id
                ORDER BY c.name
                """, (rs, row) -> new CollectionSummary(
                rs.getString("slug"), rs.getString("name"), rs.getString("description"), rs.getInt("places")));
    }

    // a list for everyone shows only kept places, the admin sees every place
    public Optional<CollectionPage> page(String slug, boolean everything) {
        List<CollectionPage> found = jdbc.query(
                "SELECT id, slug, name, description FROM collection WHERE slug = ?",
                (rs, row) -> new CollectionPage(rs.getString("slug"), rs.getString("name"),
                        rs.getString("description"), places(rs.getLong("id"), everything)),
                slug);
        return found.stream().findFirst();
    }

    // the id and search words of a list, empty when the slug is unknown
    public Optional<SearchTarget> target(String slug) {
        return jdbc.query("SELECT id, search_hint FROM collection WHERE slug = ?",
                        (rs, row) -> new SearchTarget(rs.getLong("id"), rs.getString("search_hint")), slug)
                .stream().findFirst();
    }

    // saves what the search found as suggestions and answers how many new ones were added
    @Transactional
    public int saveFound(long collectionId, FoundPlaces found) {
        int added = 0;
        int skipped = 0;
        for (FoundPlace place : found.answer().places()) {
            // a place without name, note or a link the search really cited is never saved
            if (blank(place.name()) || blank(place.note())
                    || !SourceLinks.trusted(place.sourceUrl(), found.sources())) {
                skipped++;
                continue;
            }
            String name = place.name().strip();
            String address = blank(place.address()) ? null : place.address().strip();

            // the same name twice in a list is skipped, so a removed place stays removed
            added += jdbc.update("""
                    INSERT INTO collection_place
                        (collection_id, place_id, name, address, note, source_url, source_site, source_date)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    ON CONFLICT (collection_id, lower(name)) DO NOTHING
                    """, collectionId, matchOnMap(name, address), name, address, place.note().strip(),
                    place.sourceUrl(), SourceLinks.site(place.sourceUrl()), date(place.sourceDate()));
        }
        jdbc.update("UPDATE collection SET searched_at = now() WHERE id = ?", collectionId);
        log.info("collection search for {}: {} cited links, {} suggested, {} added, {} skipped",
                collectionId, found.sources().size(), found.answer().places().size(), added, skipped);
        return added;
    }

    // the admin keeps or removes a place, false when the id is unknown
    public boolean setStatus(long placeId, String status) {
        return jdbc.update("UPDATE collection_place SET status = ? WHERE id = ?", status, placeId) == 1;
    }

    private List<CollectionPlace> places(long collectionId, boolean everything) {
        return jdbc.query("""
                SELECT cp.id, cp.name, cp.address, cp.note, cp.source_url, cp.source_site, cp.source_date,
                       cp.status, cp.place_id, p.latitude, p.longitude
                FROM collection_place cp
                LEFT JOIN place p ON p.id = cp.place_id
                WHERE cp.collection_id = ? AND (? OR cp.status = 'KEPT')
                ORDER BY cp.status = 'SUGGESTED' DESC, cp.found_at DESC
                """, (rs, row) -> {
            Date date = rs.getDate("source_date");
            return new CollectionPlace(rs.getLong("id"), rs.getString("name"), rs.getString("address"),
                    rs.getString("note"), rs.getString("source_url"), rs.getString("source_site"),
                    date == null ? null : date.toLocalDate(), rs.getString("status"), rs.getString("place_id"),
                    rs.getObject("latitude", Double.class), rs.getObject("longitude", Double.class));
        }, collectionId, everything);
    }

    // finds the place on our map with the same name, the one on the same street first
    private String matchOnMap(String name, String address) {
        String street = address == null ? "" : address.split(",")[0].strip();
        return jdbc.query("""
                SELECT id FROM place
                WHERE lower(name) = lower(?)
                ORDER BY (? <> '' AND address ILIKE '%' || ? || '%') DESC
                LIMIT 1
                """, (rs, row) -> rs.getString("id"), name, street, street)
                .stream().findFirst().orElse(null);
    }

    // the article date, or nothing when the ai gave no date or a wrong one
    private static LocalDate date(String text) {
        if (blank(text)) {
            return null;
        }
        try {
            return LocalDate.parse(text.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static boolean blank(String text) {
        return text == null || text.isBlank();
    }
}