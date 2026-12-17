package se.svent.tasting.wine;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import se.svent.tasting.ApiClient;
import se.svent.tasting.TestcontainersConfiguration;

import java.net.http.HttpResponse;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// checks the dishes from the migration and the wines for one made up kind
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.admin.password=test-password")
@Import(TestcontainersConfiguration.class)
class FoodPairingApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    private ApiClient api;
    private long testKindId;

    @BeforeEach
    void setUp() throws Exception {
        // a fixed rate and kronor, so 10 euros is always 110 kr
        jdbc.update("UPDATE exchange_rate SET per_eur = 11 WHERE currency = 'SEK'");
        jdbc.update("UPDATE app_user SET currency = 'SEK' WHERE username = 'svent'");

        // fresh test data every time, kinds and pairings are removed with the dish
        jdbc.update("DELETE FROM food_dish WHERE name = 'Test Dish'");
        jdbc.update("DELETE FROM wine_region WHERE country = 'Pairland'");

        jdbc.update("""
                INSERT INTO wine_region (country, name, colours, grapes, why, tag)
                VALUES ('Pairland', 'Pair Valley', ARRAY['RED'], 'Syrah', 'test', 'Hidden region')
                """);
        jdbc.update("""
                INSERT INTO wine_producer (region_id, name, price_min_eur, price_max_eur, colours)
                SELECT id, 'Pair Estate', 10.00, 12.00, ARRAY['RED'] FROM wine_region WHERE name = 'Pair Valley'
                """);

        jdbc.update("INSERT INTO food_dish (name, position) VALUES ('Test Dish', 99)");
        jdbc.update("""
                INSERT INTO food_kind (dish_id, name, hint, position)
                SELECT id, 'Test Kind', 'only for tests', 1 FROM food_dish WHERE name = 'Test Dish'
                """);
        testKindId = jdbc.queryForObject("SELECT id FROM food_kind WHERE name = 'Test Kind'", Long.class);

        // saved in the wrong order on purpose, the answer must still be best match first
        jdbc.update("""
                INSERT INTO food_pairing (kind_id, rank, style, colour, why, region_id)
                VALUES (?, 3, 'Third Wine', 'WHITE', 'test', NULL),
                       (?, 1, 'Best Wine', 'RED', 'test', (SELECT id FROM wine_region WHERE name = 'Pair Valley')),
                       (?, 2, 'Second Wine', 'ROSE', 'test', NULL)
                """, testKindId, testKindId, testKindId);

        api = new ApiClient(port);
        assertThat(api.login("svent", "test-password").statusCode()).isEqualTo(200);
    }

    // the eight dishes from the migration come first and in page order, each with five kinds
    @Test
    void dishes_inPageOrderWithFiveKinds() throws Exception {
        HttpResponse<String> response = api.get("/api/wine/pairing/dishes");
        assertThat(response.statusCode()).isEqualTo(200);

        List<String> dishes = JsonPath.read(response.body(), "$[*].name");
        assertThat(dishes).startsWith("Meat", "Poultry", "Fish", "Seafood",
                "Vegetarian", "Asian", "Pasta", "Cheese");

        List<String> meatKinds = JsonPath.read(response.body(), "$[0].kinds[*].name");
        assertThat(meatKinds).hasSize(5);
    }

    // best match first, the linked region comes with its label and a price in kronor
    @Test
    void wines_bestFirstWithLabel() throws Exception {
        HttpResponse<String> response = api.get("/api/wine/pairing?kind=" + testKindId);
        assertThat(response.statusCode()).isEqualTo(200);

        List<String> styles = JsonPath.read(response.body(), "$.wines[*].style");
        assertThat(styles).containsExactly("Best Wine", "Second Wine", "Third Wine");

        String region = JsonPath.read(response.body(), "$.wines[0].region.region");
        assertThat(region).isEqualTo("Pair Valley");

        // 10 euros with the rate 11 is 110 kr
        Integer price = JsonPath.read(response.body(), "$.wines[0].region.producers[0].priceMin");
        assertThat(price).isEqualTo(110);

        // a wine without a region still shows, just without a label
        Object noLabel = JsonPath.read(response.body(), "$.wines[1].region");
        assertThat(noLabel).isNull();
    }

    // a kind that does not exist gives 400
    @Test
    void unknownKind_returns400() throws Exception {
        HttpResponse<String> response = api.get("/api/wine/pairing?kind=999999");

        assertThat(response.statusCode()).isEqualTo(400);
    }
}