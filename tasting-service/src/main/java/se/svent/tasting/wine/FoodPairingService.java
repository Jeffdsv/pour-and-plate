package se.svent.tasting.wine;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import se.svent.tasting.currency.CurrencyCode;
import se.svent.tasting.wine.GemsResponse.GemRegion;
import se.svent.tasting.wine.GuideLabelCleaner.CleanLabel;
import se.svent.tasting.wine.PairingAnswer.PairingSuggestion;
import se.svent.tasting.wine.PairingGuideService.FoundPairing;
import se.svent.tasting.wine.PairingDish.Kind;
import se.svent.tasting.wine.PairingWines.PairingWine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

// the dishes and wines for the food and wine page
@Service
public class FoodPairingService {

    private static final int MAX_WINES = 3;

    private final JdbcTemplate jdbc;
    private final WineGemService gems;
    private final GuideLabelCleaner cleaner;
    private final WineGuideStore store;

    public FoodPairingService(JdbcTemplate jdbc, WineGemService gems, GuideLabelCleaner cleaner, WineGuideStore store) {
        this.jdbc = jdbc;
        this.gems = gems;
        this.cleaner = cleaner;
        this.store = store;
    }

    // all dishes with their kinds, in the order they are shown on the page
    public List<PairingDish> dishes() {
        // the map keeps the dish order from the query
        Map<Long, String> names = new LinkedHashMap<>();
        Map<Long, List<Kind>> kinds = new LinkedHashMap<>();

        jdbc.query("""
                SELECT d.id AS dish_id, d.name AS dish_name,
                       k.id AS kind_id, k.name AS kind_name, k.hint
                FROM food_dish d
                JOIN food_kind k ON k.dish_id = d.id
                ORDER BY d.position, k.position
                """, rs -> {
            long dishId = rs.getLong("dish_id");
            names.putIfAbsent(dishId, rs.getString("dish_name"));
            kinds.computeIfAbsent(dishId, id -> new ArrayList<>())
                    .add(new Kind(rs.getLong("kind_id"), rs.getString("kind_name"), rs.getString("hint")));
        });

        return names.entrySet().stream()
                .map(dish -> new PairingDish(dish.getKey(), dish.getValue(), kinds.get(dish.getKey())))
                .toList();
    }

    // the wines for one kind and one preference, with the gem label when the region is in our list
    // a typed dish has no dish above it, so the dish is empty then
    public PairingWines wines(long kindId, WinePreference preference, CurrencyCode currency) {
        List<String[]> kind = jdbc.query("""
                SELECT d.name AS dish_name, k.name AS kind_name
                FROM food_kind k
                LEFT JOIN food_dish d ON d.id = k.dish_id
                WHERE k.id = ?
                """, (rs, row) -> new String[]{rs.getString("dish_name"), rs.getString("kind_name")}, kindId);
        if (kind.isEmpty()) {
            throw new IllegalArgumentException("unknown kind");
        }

        // the region name comes along so we can find its label below
        record Row(int rank, String style, String colour, String why, String source, String region, String url) {
        }
        List<Row> rows = jdbc.query("""
                SELECT p.rank, p.style, p.colour, p.why, p.source, r.name AS region, p.source_url
                FROM food_pairing p
                LEFT JOIN wine_region r ON r.id = p.region_id
                WHERE p.kind_id = ? AND p.preference = ?
                ORDER BY p.rank
                """, (rs, row) -> new Row(rs.getInt("rank"), rs.getString("style"), rs.getString("colour"),
                        rs.getString("why"), rs.getString("source"), rs.getString("region"), rs.getString("source_url")),
                kindId, preference.name());

        // the labels are built by the gems service, so prices are already in the users currency
        List<String> regionNames = rows.stream().map(Row::region).filter(Objects::nonNull).toList();
        Map<String, GemRegion> labels = new HashMap<>();
        for (GemRegion region : gems.byNames(regionNames, currency)) {
            labels.put(region.region().toLowerCase(Locale.ROOT), region);
        }

        List<PairingWine> wines = rows.stream()
                .map(r -> new PairingWine(r.rank(), r.style(), r.colour(), r.why(), r.source(),
                        r.region() == null ? null : labels.get(r.region().toLowerCase(Locale.ROOT)),
                        r.url(), SourceLinks.site(r.url())))
                .toList();

        return new PairingWines(kindId, kind.get(0)[0], kind.get(0)[1], preference, currency, wines);
    }

    // a typed dish someone already asked about, whatever the capitals
    public Optional<PairingWines> asked(String dish, CurrencyCode currency) {
        List<Long> ids = jdbc.queryForList(
                "SELECT id FROM food_kind WHERE dish_id IS NULL AND lower(name) = lower(?)", Long.class, dish);
        return ids.isEmpty() ? Optional.empty() : Optional.of(wines(ids.get(0), WinePreference.SUGGESTED, currency));
    }

    // a typed dish: checks the ai answer, saves the dish with its wines and gives back the same answer as a curated kind
    @Transactional
    public PairingWines saveAsked(String dish, FoundPairing found, CurrencyCode currency) {
        List<CleanWine> clean = clean(found, WinePreference.SUGGESTED);

        // nothing we can trust, for example when the message was not about food, so nothing is saved
        if (clean.isEmpty()) {
            return new PairingWines(null, null, dish, WinePreference.SUGGESTED, currency, List.of());
        }

        // if someone saved the same dish a moment ago, their row is kept
        jdbc.update("INSERT INTO food_kind (name, position) VALUES (?, 0) ON CONFLICT DO NOTHING", dish);
        Long kindId = jdbc.queryForObject(
                "SELECT id FROM food_kind WHERE dish_id IS NULL AND lower(name) = lower(?)", Long.class, dish);

        insert(kindId, WinePreference.SUGGESTED, clean);
        return wines(kindId, WinePreference.SUGGESTED, currency);
    }

    // three whites or three reds for a kind that already exists, only the wines of that colour are kept
    @Transactional
    public PairingWines savePreference(long kindId, WinePreference preference, FoundPairing found, CurrencyCode currency) {
        insert(kindId, preference, clean(found, preference));
        return wines(kindId, preference, currency);
    }

    // a wine we can show and trust, region is a name from wine_region or empty
    private record CleanWine(String style, String colour, String why, String region, String sourceUrl) {
    }

    // the checks every ai wine goes through before it is saved
    private List<CleanWine> clean(FoundPairing found, WinePreference preference) {
        List<CleanWine> clean = new ArrayList<>();
        List<PairingSuggestion> suggestions = found.answer().wines() == null ? List.of() : found.answer().wines();

        for (PairingSuggestion suggestion : suggestions) {
            if (suggestion == null) {
                continue;
            }
            String style = cut(suggestion.style(), 120);
            String colour = colour(suggestion.colour());
            String why = cut(suggestion.why(), 300);
            String url = cut(suggestion.sourceUrl(), 500);

            // a wine without a style, a colour, a reason or a link the search really cited is left out
            if (style.isEmpty() || colour == null || why.isEmpty() || !SourceLinks.trusted(url, found.sources())) {
                continue;
            }
            // whites must be white and reds must be red
            if (preference != WinePreference.SUGGESTED && !preference.name().equals(colour)) {
                continue;
            }

            // the region goes through the same checks as the guide, new ones are saved with the AI source
            List<CleanLabel> label = cleaner.clean(Collections.singletonList(suggestion.region()));
            List<String> saved = store.save(label);
            clean.add(new CleanWine(style, colour, why, saved.isEmpty() ? null : saved.get(0), url));

            if (clean.size() == MAX_WINES) {
                break;
            }
        }
        return clean;
    }

    private void insert(long kindId, WinePreference preference, List<CleanWine> wines) {
        for (int i = 0; i < wines.size(); i++) {
            CleanWine wine = wines.get(i);
            jdbc.update("""
                    INSERT INTO food_pairing (kind_id, preference, rank, style, colour, why, region_id, source, source_url)
                    VALUES (?, ?, ?, ?, ?, ?, (SELECT id FROM wine_region WHERE name = ?), 'AI', ?)
                    ON CONFLICT (kind_id, preference, rank) DO NOTHING
                    """, kindId, preference.name(), i + 1, wine.style(), wine.colour(), wine.why(),
                    wine.region(), wine.sourceUrl());
        }
    }

    // Red or rosé become RED or ROSE, anything else is not a colour we show
    private String colour(String colour) {
        if (colour == null) {
            return null;
        }
        String upper = colour.strip().toUpperCase(Locale.ROOT).replace("É", "E");
        for (WineColour known : WineColour.values()) {
            if (known.name().equals(upper)) {
                return upper;
            }
        }
        return null;
    }

    // trims the text and cuts it so it fits the column
    private String cut(String text, int max) {
        if (text == null) {
            return "";
        }
        String trimmed = text.strip();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max).strip();
    }
}