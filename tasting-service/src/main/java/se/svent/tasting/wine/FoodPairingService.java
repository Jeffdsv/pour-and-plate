package se.svent.tasting.wine;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import se.svent.tasting.wine.PairingDish.Kind;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// the dishes and wines for the food and wine page
@Service
public class FoodPairingService {

    private final JdbcTemplate jdbc;

    public FoodPairingService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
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
}