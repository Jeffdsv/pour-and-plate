package se.svent.tasting.wine;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import se.svent.tasting.wine.GuideLabelCleaner.CleanLabel;
import se.svent.tasting.wine.GuideLabelCleaner.CleanProducer;

import java.util.ArrayList;
import java.util.List;

// saves what the guide found, new regions and producers get the AI source
@Service
public class WineGuideStore {

    private final JdbcTemplate jdbc;

    public WineGuideStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // a region row we already have, its id and its name as it is written in the database
    private record Found(Long id, String name) {
    }

    // saves new regions and producers and gives back the region names in the database
    @Transactional
    public List<String> save(List<CleanLabel> labels) {
        List<String> names = new ArrayList<>();
        for (CleanLabel label : labels) {
            Found region = find(label.region());

            // a region we dont have yet is added, one we have is left as it is
            if (region == null) {
                jdbc.update("""
                        INSERT INTO wine_region (country, name, colours, grapes, style, look_for, why, tag, source)
                        VALUES (?, ?, string_to_array(?, ','), ?, ?, ?, ?, ?, 'AI')
                        ON CONFLICT (name) DO NOTHING
                        """,
                        label.country(), label.region(), String.join(",", label.colours()),
                        label.grapes(), label.style(), label.lookFor(), label.why(), label.tag());
                region = find(label.region());
            }

            // producers we already have in this region are skipped
            for (CleanProducer producer : label.producers()) {
                // ai producers get the colours of their label
                jdbc.update("""
                        INSERT INTO wine_producer (region_id, name, note, price_min_eur, price_max_eur, colours, source)
                        VALUES (?, ?, ?, ?, ?, string_to_array(?, ','), 'AI')
                        ON CONFLICT (region_id, name) DO NOTHING
                        """,
                        region.id(), producer.name(), producer.note(),
                        producer.priceMinEur(), producer.priceMaxEur(), String.join(",", label.colours()));
            }
            names.add(region.name());
        }
        return names;
    }

    // finds a region whatever the capitals, or null if we dont have it
    private Found find(String name) {
        List<Found> found = jdbc.query(
                "SELECT id, name FROM wine_region WHERE lower(name) = lower(?)",
                (rs, row) -> new Found(rs.getLong("id"), rs.getString("name")),
                name);
        return found.isEmpty() ? null : found.get(0);
    }
}