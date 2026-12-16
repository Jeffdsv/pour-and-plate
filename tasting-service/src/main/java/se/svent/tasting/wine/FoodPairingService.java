package se.svent.tasting.wine;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import se.svent.tasting.currency.CurrencyCode;
import se.svent.tasting.wine.GemsResponse.GemRegion;
import se.svent.tasting.wine.PairingDish.Kind;
import se.svent.tasting.wine.PairingWines.PairingWine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

// the dishes and wines for the food and wine page
@Service
public class FoodPairingService {

    private final JdbcTemplate jdbc;
    private final WineGemService gems;

    public FoodPairingService(JdbcTemplate jdbc, WineGemService gems) {
        this.jdbc = jdbc;
        this.gems = gems;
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

    // the wines for one kind, with the gem label when the region is in our list
    public PairingWines wines(long kindId, CurrencyCode currency) {
        List<String[]> kind = jdbc.query("""
                SELECT d.name AS dish_name, k.name AS kind_name
                FROM food_kind k
                JOIN food_dish d ON d.id = k.dish_id
                WHERE k.id = ?
                """, (rs, row) -> new String[]{rs.getString("dish_name"), rs.getString("kind_name")}, kindId);
        if (kind.isEmpty()) {
            throw new IllegalArgumentException("unknown kind");
        }

        // the region name comes along so we can find its label below
        record Row(int rank, String style, String colour, String why, String source, String region) {
        }
        List<Row> rows = jdbc.query("""
                SELECT p.rank, p.style, p.colour, p.why, p.source, r.name AS region
                FROM food_pairing p
                LEFT JOIN wine_region r ON r.id = p.region_id
                WHERE p.kind_id = ?
                ORDER BY p.rank
                """, (rs, row) -> new Row(rs.getInt("rank"), rs.getString("style"), rs.getString("colour"),
                rs.getString("why"), rs.getString("source"), rs.getString("region")), kindId);

        // the labels are built by the gems service, so prices are already in the users currency
        List<String> regionNames = rows.stream().map(Row::region).filter(Objects::nonNull).toList();
        Map<String, GemRegion> labels = new HashMap<>();
        for (GemRegion region : gems.byNames(regionNames, currency)) {
            labels.put(region.region().toLowerCase(Locale.ROOT), region);
        }

        List<PairingWine> wines = rows.stream()
                .map(r -> new PairingWine(r.rank(), r.style(), r.colour(), r.why(), r.source(),
                        r.region() == null ? null : labels.get(r.region().toLowerCase(Locale.ROOT))))
                .toList();

        return new PairingWines(kindId, kind.get(0)[0], kind.get(0)[1], currency, wines);
    }
}