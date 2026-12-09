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

// checks the filters and the budget rule on a small made up wine country
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.admin.password=test-password")
@Import(TestcontainersConfiguration.class)
class WineGemApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    private ApiClient api;

    @BeforeEach
    void setUp() throws Exception {
        // a fixed rate and kronor, so 300 kr is always 27.27 euros
        jdbc.update("UPDATE exchange_rate SET per_eur = 11 WHERE currency = 'SEK'");
        jdbc.update("UPDATE app_user SET currency = 'SEK' WHERE username = 'svent'");

        // fresh test regions every time, their producers are removed with them
        jdbc.update("DELETE FROM wine_region WHERE country = 'Testland'");
        jdbc.update("""
                INSERT INTO wine_region (country, name, colours, grapes, why, tag) VALUES
                ('Testland', 'Test Valley', ARRAY['RED'], 'Syrah', 'test', 'Hidden region'),
                ('Testland', 'Test Hills', ARRAY['WHITE'], 'Chenin Blanc', 'test', 'Hidden region'),
                ('Testland', 'Test Coast', ARRAY['RED'], 'Syrah', 'test', 'Hidden region')
                """);
        jdbc.update("""
                INSERT INTO wine_producer (region_id, name, price_min_eur, price_max_eur, colours)
                SELECT r.id, v.name, v.min, v.max, r.colours
                FROM (VALUES
                    ('Test Valley', 'Cheap Estate', 10.00, 15.00),
                    ('Test Valley', 'Pricey Estate', 50.00, 60.00),
                    ('Test Valley', 'Unknown Estate', NULL, NULL),
                    ('Test Hills', 'Unknown Hills', NULL, NULL),
                    ('Test Coast', 'Pricey Coast', 40.00, 45.00)
                ) AS v (region, name, min, max)
                JOIN wine_region r ON r.name = v.region
                """);

        api = new ApiClient(port);
        assertThat(api.login("svent", "test-password").statusCode()).isEqualTo(200);
    }

    // without a budget every region and every producer is shown
    @Test
    void noBudget_showsEverything() throws Exception {
        HttpResponse<String> response = api.get("/api/wine/gems?country=Testland");
        assertThat(response.statusCode()).isEqualTo(200);

        List<String> regions = JsonPath.read(response.body(), "$.gems[*].region");
        assertThat(regions).containsExactly("Test Coast", "Test Hills", "Test Valley");

        List<String> valley = JsonPath.read(response.body(), "$.gems[2].producers[*].name");
        assertThat(valley).containsExactly("Cheap Estate", "Pricey Estate", "Unknown Estate");
    }

    // 300 kr keeps only regions with a known price that fits, unknown prices come last
    @Test
    void budget_hidesTooExpensive_keepsUnknownLast() throws Exception {
        HttpResponse<String> response = api.get("/api/wine/gems?country=Testland&maxPrice=300");

        List<String> regions = JsonPath.read(response.body(), "$.gems[*].region");
        assertThat(regions).containsExactly("Test Valley");

        List<String> producers = JsonPath.read(response.body(), "$.gems[0].producers[*].name");
        assertThat(producers).containsExactly("Cheap Estate", "Unknown Estate");

        // 10 euros with the rate 11 is 110 kr
        Integer price = JsonPath.read(response.body(), "$.gems[0].producers[0].priceMin");
        assertThat(price).isEqualTo(110);
        String currency = JsonPath.read(response.body(), "$.currency");
        assertThat(currency).isEqualTo("SEK");
    }

    // clicking the white bottle shows only white regions
    @Test
    void colour_showsOnlyThatColour() throws Exception {
        HttpResponse<String> response = api.get("/api/wine/gems?country=Testland&colour=WHITE");

        List<String> regions = JsonPath.read(response.body(), "$.gems[*].region");
        assertThat(regions).containsExactly("Test Hills");
    }

    // a region with both colours only shows the producers of the picked colour
    @Test
    void colour_showsOnlyProducersOfThatColour() throws Exception {
        jdbc.update("""
                INSERT INTO wine_region (country, name, colours, grapes, why, tag)
                VALUES ('Testland', 'Test Mixed', ARRAY['RED', 'WHITE'], 'Syrah, Chenin Blanc', 'test', 'Hidden region')
                """);
        jdbc.update("""
                INSERT INTO wine_producer (region_id, name, colours)
                SELECT r.id, v.name, v.colours
                FROM (VALUES ('Red Only Estate', ARRAY['RED']), ('White Estate', ARRAY['WHITE'])) AS v (name, colours)
                JOIN wine_region r ON r.name = 'Test Mixed'
                """);

        HttpResponse<String> response = api.get("/api/wine/gems?country=Testland&colour=WHITE");

        List<String> producers = JsonPath.read(response.body(), "$.gems[?(@.region == 'Test Mixed')].producers[*].name");
        assertThat(producers).containsExactly("White Estate");
    }

    // a colour that is not in the rack gives 400
    @Test
    void unknownColour_returns400() throws Exception {
        HttpResponse<String> response = api.get("/api/wine/gems?colour=PINK");

        assertThat(response.statusCode()).isEqualTo(400);
    }

    // a budget of zero makes no sense and gives 400
    @Test
    void zeroBudget_returns400() throws Exception {
        HttpResponse<String> response = api.get("/api/wine/gems?maxPrice=0");

        assertThat(response.statusCode()).isEqualTo(400);
    }

    // the tests have no api key, so the guide is turned off and says so
    @Test
    void guideWithoutKey_returns503() throws Exception {
        HttpResponse<String> response = api.post("/api/wine/guide", """
                { "message": "A red wine?", "history": [] }
                """);

        assertThat(response.statusCode()).isEqualTo(503);
    }
}