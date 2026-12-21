package se.svent.tasting.wine;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import se.svent.tasting.ApiClient;
import se.svent.tasting.TestcontainersConfiguration;
import se.svent.tasting.wine.BottleAnswer.BottleSuggestion;
import se.svent.tasting.wine.BottleFinderService.FoundBottles;

import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// tests the bottle finder endpoint with a fake finder, so claude is never called and no credits are used
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.admin.password=test-password", "app.ai.api-key=test-key"})
@Import(TestcontainersConfiguration.class)
class FoodPairingBottlesApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    // the fake finder, each test decides what it finds
    @MockitoBean
    private BottleFinderService finder;

    private ApiClient api;
    private long kindId;

    @BeforeEach
    void setUp() throws Exception {
        // a fixed rate and kronor, so 20 euros is always 220 kr
        jdbc.update("UPDATE exchange_rate SET per_eur = 11 WHERE currency = 'SEK'");
        jdbc.update("UPDATE app_user SET currency = 'SEK' WHERE username = 'svent'");
        jdbc.update("DELETE FROM ai_guide_usage");

        // fresh test data, kinds, wines and bottles are removed with the dish
        jdbc.update("DELETE FROM food_dish WHERE name = 'Bottle Dish'");
        jdbc.update("INSERT INTO food_dish (name, position) VALUES ('Bottle Dish', 98)");
        jdbc.update("""
                INSERT INTO food_kind (dish_id, name, position)
                SELECT id, 'Bottle Kind', 1 FROM food_dish WHERE name = 'Bottle Dish'
                """);
        kindId = jdbc.queryForObject("SELECT id FROM food_kind WHERE name = 'Bottle Kind'", Long.class);
        jdbc.update("""
                INSERT INTO food_pairing (kind_id, rank, style, colour, why)
                VALUES (?, 1, 'Test Chablis', 'WHITE', 'test')
                """, kindId);

        api = new ApiClient(port);
        assertThat(api.login("svent", "test-password").statusCode()).isEqualTo(200);
    }

    // a look without search is free: nothing saved yet, so the ai is never asked and no question is used
    @Test
    void lookWithoutSearch_neverAsksTheAi() throws Exception {
        HttpResponse<String> response = askBottles("GEMS", "SE", false);
        assertThat(response.statusCode()).isEqualTo(200);

        Boolean searched = JsonPath.read(response.body(), "$.searched");
        assertThat(searched).isFalse();
        verify(finder, never()).find(anyString(), anyString(), any(), any(), anyString());
        Integer used = jdbc.queryForObject("SELECT count(*) FROM ai_guide_usage", Integer.class);
        assertThat(used).isZero();
    }

    // trusted bottles are saved once, a bottle with a link the search never cited is thrown away
    @Test
    void bottles_areSavedOnce_andUntrustedLinksAreDropped() throws Exception {
        when(finder.find(anyString(), anyString(), any(), any(), anyString())).thenReturn(new FoundBottles(
                new BottleAnswer(List.of(
                        bottle("Estate A", 220, "SEK", "https://www.decanter.com/review/a"),
                        bottle("Made Up", 15, "EUR", "https://example.com/not-cited"),
                        bottle("Estate C", 20, "EUR", "https://alltomvin.se/c/"))),
                Set.of("https://www.decanter.com/review/a", "https://alltomvin.se/c")));

        HttpResponse<String> first = askBottles("GEMS", "SE", true);
        assertThat(first.statusCode()).isEqualTo(200);

        List<String> producers = JsonPath.read(first.body(), "$.bottles[*].producer");
        assertThat(producers).containsExactly("Estate A", "Estate C");
        List<Integer> ranks = JsonPath.read(first.body(), "$.bottles[*].rank");
        assertThat(ranks).containsExactly(1, 2);

        // 220 kr is saved as 20 euros and shown again as 220 kr, 20 euros is also 220 kr
        List<Integer> prices = JsonPath.read(first.body(), "$.bottles[*].price");
        assertThat(prices).containsExactly(220, 220);

        String site = JsonPath.read(first.body(), "$.bottles[0].site");
        assertThat(site).isEqualTo("decanter.com");
        String source = JsonPath.read(first.body(), "$.bottles[0].source");
        assertThat(source).isEqualTo("AI");

        // a free look afterwards finds the saved bottles
        HttpResponse<String> second = askBottles("GEMS", "SE", false);
        Boolean searched = JsonPath.read(second.body(), "$.searched");
        assertThat(searched).isTrue();
        List<String> again = JsonPath.read(second.body(), "$.bottles[*].producer");
        assertThat(again).containsExactly("Estate A", "Estate C");
        verify(finder, times(1)).find(anyString(), anyString(), any(), any(), anyString());
    }

    // the other market is its own search, so the finder is asked again
    @Test
    void otherMarket_isAskedSeparately() throws Exception {
        when(finder.find(anyString(), anyString(), any(), any(), anyString())).thenReturn(new FoundBottles(
                new BottleAnswer(List.of(bottle("Estate A", 20, "EUR", "https://www.decanter.com/a"))),
                Set.of("https://www.decanter.com/a")));

        askBottles("GEMS", "SE", true);
        askBottles("GEMS", "ANY", true);

        verify(finder, times(2)).find(anyString(), anyString(), any(), any(), anyString());
    }

    // without a single cited source nothing can be trusted, so nothing is saved
    @Test
    void noSources_savesNothing() throws Exception {
        when(finder.find(anyString(), anyString(), any(), any(), anyString()))
                .thenReturn(new FoundBottles(new BottleAnswer(List.of()), Set.of()));

        HttpResponse<String> response = askBottles("CLASSICS", "ANY", true);
        assertThat(response.statusCode()).isEqualTo(200);

        List<Object> found = JsonPath.read(response.body(), "$.bottles");
        assertThat(found).isEmpty();
        Integer saved = jdbc.queryForObject("""
                SELECT count(*) FROM food_bottle b JOIN food_pairing p ON p.id = b.pairing_id
                WHERE p.kind_id = ?
                """, Integer.class, kindId);
        assertThat(saved).isZero();
    }

    // at the daily limit the answer is 429 and the finder is never asked
    @Test
    void limitReached_returns429() throws Exception {
        // the admin has no limit, so svent is a normal friend in this test
        jdbc.update("UPDATE app_user SET role = 'FRIEND' WHERE username = 'svent'");
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Stockholm"));
        jdbc.update("""
                INSERT INTO ai_guide_usage (user_id, day, questions)
                SELECT id, ?, 40 FROM app_user WHERE username = 'svent'
                """, today);

        try {
            HttpResponse<String> response = askBottles("GEMS", "SE", true);

            assertThat(response.statusCode()).isEqualTo(429);
            verify(finder, never()).find(anyString(), anyString(), any(), any(), anyString());
        } finally {
            // the other tests need svent as admin again
            jdbc.update("UPDATE app_user SET role = 'ADMIN' WHERE username = 'svent'");
        }
    }

    // a wine that does not exist for this kind gives 400
    @Test
    void unknownWine_returns400() throws Exception {
        HttpResponse<String> response = api.post("/api/wine/pairing/bottles", """
                { "kind": %d, "rank": 3, "mode": "GEMS", "market": "SE", "search": false }
                """.formatted(kindId));

        assertThat(response.statusCode()).isEqualTo(400);
    }

    // helpers

    private HttpResponse<String> askBottles(String mode, String market, boolean search) throws Exception {
        return api.post("/api/wine/pairing/bottles", """
                { "kind": %d, "rank": 1, "mode": "%s", "market": "%s", "search": %b }
                """.formatted(kindId, mode, market, search));
    }

    private BottleSuggestion bottle(String producer, double price, String currency, String url) {
        return new BottleSuggestion(producer, "Test Wine", "France", "Chablis", price, currency,
                "Fresh with the fish", url);
    }
}