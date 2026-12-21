package se.svent.tasting.wine;

import com.anthropic.errors.AnthropicException;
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
import se.svent.tasting.wine.GuideAnswer.GuideLabel;
import se.svent.tasting.wine.GuideAnswer.GuideProducer;
import se.svent.tasting.wine.PairingAnswer.PairingSuggestion;
import se.svent.tasting.wine.PairingGuideService.FoundPairing;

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

// tests typed dishes and whites or reds with a fake sommelier, so claude is never called and no credits are used
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.admin.password=test-password", "app.ai.api-key=test-key"})
@Import(TestcontainersConfiguration.class)
class FoodPairingAskApiIntegrationTest {

    private static final String CITED = "https://www.decanter.com/pairing";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    // the fake sommelier, each test decides what it answers
    @MockitoBean
    private PairingGuideService sommelier;

    private ApiClient api;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.update("UPDATE exchange_rate SET per_eur = 11 WHERE currency = 'SEK'");
        jdbc.update("UPDATE app_user SET currency = 'SEK' WHERE username = 'svent'");
        jdbc.update("DELETE FROM ai_guide_usage");

        // typed dishes have no dish above them, their wines are removed with them
        jdbc.update("DELETE FROM food_kind WHERE dish_id IS NULL");
        jdbc.update("DELETE FROM food_pairing WHERE preference <> 'SUGGESTED'");
        jdbc.update("DELETE FROM wine_region WHERE country = 'Askland'");

        api = new ApiClient(port);
        assertThat(api.login("svent", "test-password").statusCode()).isEqualTo(200);
    }

    // a new dish is asked once and saved with its source, the same dish again comes from the database
    @Test
    void newDish_isSavedAndOnlyAskedOnce() throws Exception {
        when(sommelier.ask(anyString(), any())).thenReturn(found(
                new PairingSuggestion("Best Wine", "red", "Fits the lamb", label("Ask Ridge"), CITED),
                new PairingSuggestion("Blue Wine", "BLUE", "Not a real colour", null, CITED),
                new PairingSuggestion("Made Up", "WHITE", "Link never cited", null, "https://example.com/x"),
                new PairingSuggestion("Plain Wine", "WHITE", "Fresh with the spices", null, CITED + "/")));

        HttpResponse<String> first = ask("Lamb tagine");
        assertThat(first.statusCode()).isEqualTo(200);

        // the blue wine and the uncited link are left out, the others move up and keep their order
        List<String> styles = JsonPath.read(first.body(), "$.wines[*].style");
        assertThat(styles).containsExactly("Best Wine", "Plain Wine");
        List<Integer> ranks = JsonPath.read(first.body(), "$.wines[*].rank");
        assertThat(ranks).containsExactly(1, 2);

        // every ai wine shows where it came from
        String site = JsonPath.read(first.body(), "$.wines[0].site");
        assertThat(site).isEqualTo("decanter.com");

        // the new region is saved with the AI source and shown with its price in kronor
        String region = JsonPath.read(first.body(), "$.wines[0].region.region");
        assertThat(region).isEqualTo("Ask Ridge");
        Integer price = JsonPath.read(first.body(), "$.wines[0].region.producers[0].priceMin");
        assertThat(price).isEqualTo(110);

        // other capitals and extra spaces, still the same dish
        HttpResponse<String> second = ask("  LAMB   tagine ");
        Integer firstId = JsonPath.read(first.body(), "$.kindId");
        Integer secondId = JsonPath.read(second.body(), "$.kindId");
        assertThat(secondId).isEqualTo(firstId);
        verify(sommelier, times(1)).ask(anyString(), any());
    }

    // without a single cited source nothing is saved
    @Test
    void noSources_savesNothing() throws Exception {
        when(sommelier.ask(anyString(), any())).thenReturn(new FoundPairing(new PairingAnswer(List.of()), Set.of()));

        HttpResponse<String> response = ask("What is the weather");
        assertThat(response.statusCode()).isEqualTo(200);

        List<Object> wines = JsonPath.read(response.body(), "$.wines");
        assertThat(wines).isEmpty();
        Integer saved = jdbc.queryForObject("SELECT count(*) FROM food_kind WHERE dish_id IS NULL", Integer.class);
        assertThat(saved).isZero();
    }

    // three whites: a free look first, then one search, only white wines are kept
    @Test
    void whites_lookIsFree_andOnlyWhitesAreSaved() throws Exception {
        long kind = jdbc.queryForObject("SELECT min(id) FROM food_kind WHERE dish_id IS NOT NULL", Long.class);

        HttpResponse<String> look = colour(kind, "WHITE", false);
        List<Object> none = JsonPath.read(look.body(), "$.wines");
        assertThat(none).isEmpty();
        verify(sommelier, never()).ask(anyString(), any());

        when(sommelier.ask(anyString(), any())).thenReturn(found(
                new PairingSuggestion("White One", "WHITE", "Crisp", null, CITED),
                new PairingSuggestion("Sneaky Red", "RED", "Not white", null, CITED),
                new PairingSuggestion("White Two", "WHITE", "Round", null, CITED)));

        HttpResponse<String> search = colour(kind, "WHITE", true);
        List<String> styles = JsonPath.read(search.body(), "$.wines[*].style");
        assertThat(styles).containsExactly("White One", "White Two");
        String preference = JsonPath.read(search.body(), "$.preference");
        assertThat(preference).isEqualTo("WHITE");

        // our own suggestion for the kind is untouched
        HttpResponse<String> ours = api.get("/api/wine/pairing?kind=" + kind);
        List<String> source = JsonPath.read(ours.body(), "$.wines[*].source");
        assertThat(source).containsOnly("CURATED");
    }

    // at the daily limit the answer is 429 and the sommelier is never asked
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
            HttpResponse<String> response = ask("Lamb tagine");

            assertThat(response.statusCode()).isEqualTo(429);
            verify(sommelier, never()).ask(anyString(), any());
        } finally {
            // the other tests need svent as admin again
            jdbc.update("UPDATE app_user SET role = 'ADMIN' WHERE username = 'svent'");
        }
    }

    // when claude fails the user gets 503 instead of a crash
    @Test
    void claudeFails_returns503() throws Exception {
        when(sommelier.ask(anyString(), any())).thenThrow(new AnthropicException("claude is down"));

        HttpResponse<String> response = ask("Lamb tagine");

        assertThat(response.statusCode()).isEqualTo(503);
    }

    // helpers

    private HttpResponse<String> ask(String dish) throws Exception {
        return api.post("/api/wine/pairing/ask", """
                { "dish": "%s" }
                """.formatted(dish));
    }

    private HttpResponse<String> colour(long kind, String preference, boolean search) throws Exception {
        return api.post("/api/wine/pairing/colour", """
                { "kind": %d, "preference": "%s", "search": %b }
                """.formatted(kind, preference, search));
    }

    private FoundPairing found(PairingSuggestion... wines) {
        return new FoundPairing(new PairingAnswer(List.of(wines)), Set.of(CITED));
    }

    private GuideLabel label(String region) {
        return new GuideLabel("Askland", region, List.of("RED"), "Syrah", "Fresh", "Old vines",
                "AI text", "Old vines",
                List.of(new GuideProducer("Ridge Estate", "The red", 10, 15)));
    }
}