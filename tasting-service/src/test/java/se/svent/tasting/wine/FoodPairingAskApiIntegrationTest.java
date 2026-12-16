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

import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// tests typed dishes with a fake sommelier, so claude is never called and no credits are used
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.admin.password=test-password", "app.ai.api-key=test-key"})
@Import(TestcontainersConfiguration.class)
class FoodPairingAskApiIntegrationTest {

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
        jdbc.update("DELETE FROM wine_region WHERE country = 'Askland'");

        api = new ApiClient(port);
        assertThat(api.login("svent", "test-password").statusCode()).isEqualTo(200);
    }

    // a new dish is asked once and saved, the same dish again comes from the database
    @Test
    void newDish_isSavedAndOnlyAskedOnce() throws Exception {
        when(sommelier.ask(anyString())).thenReturn(new PairingAnswer(List.of(
                new PairingSuggestion("Best Wine", "red", "Fits the lamb", label("Ask Ridge")),
                new PairingSuggestion("Blue Wine", "BLUE", "Not a real colour", null),
                new PairingSuggestion("Plain Wine", "WHITE", "Fresh with the spices", null))));

        HttpResponse<String> first = ask("Lamb tagine");
        assertThat(first.statusCode()).isEqualTo(200);

        // the blue wine is left out, the others move up and keep their order
        List<String> styles = JsonPath.read(first.body(), "$.wines[*].style");
        assertThat(styles).containsExactly("Best Wine", "Plain Wine");
        List<Integer> ranks = JsonPath.read(first.body(), "$.wines[*].rank");
        assertThat(ranks).containsExactly(1, 2);

        // the new region is saved with the AI source and shown with its price in kronor
        String region = JsonPath.read(first.body(), "$.wines[0].region.region");
        assertThat(region).isEqualTo("Ask Ridge");
        Integer price = JsonPath.read(first.body(), "$.wines[0].region.producers[0].priceMin");
        assertThat(price).isEqualTo(110);
        String source = JsonPath.read(first.body(), "$.wines[0].source");
        assertThat(source).isEqualTo("AI");

        // other capitals and extra spaces, still the same dish
        HttpResponse<String> second = ask("  LAMB   tagine ");
        assertThat(second.statusCode()).isEqualTo(200);

        Integer firstId = JsonPath.read(first.body(), "$.kindId");
        Integer secondId = JsonPath.read(second.body(), "$.kindId");
        assertThat(secondId).isEqualTo(firstId);
        verify(sommelier, times(1)).ask(anyString());
    }

    // a message that is not food gives no wines and nothing is saved
    @Test
    void notFood_savesNothing() throws Exception {
        when(sommelier.ask(anyString())).thenReturn(new PairingAnswer(List.of()));

        HttpResponse<String> response = ask("What is the weather");
        assertThat(response.statusCode()).isEqualTo(200);

        List<Object> wines = JsonPath.read(response.body(), "$.wines");
        assertThat(wines).isEmpty();
        Integer saved = jdbc.queryForObject("SELECT count(*) FROM food_kind WHERE dish_id IS NULL", Integer.class);
        assertThat(saved).isZero();
    }

    // at the daily limit the answer is 429 and the sommelier is never asked
    @Test
    void limitReached_returns429() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Stockholm"));
        jdbc.update("""
                INSERT INTO ai_guide_usage (user_id, day, questions)
                SELECT id, ?, 40 FROM app_user WHERE username = 'svent'
                """, today);

        HttpResponse<String> response = ask("Lamb tagine");

        assertThat(response.statusCode()).isEqualTo(429);
        verify(sommelier, never()).ask(anyString());
    }

    // when claude fails the user gets 503 instead of a crash
    @Test
    void claudeFails_returns503() throws Exception {
        when(sommelier.ask(anyString())).thenThrow(new AnthropicException("claude is down"));

        HttpResponse<String> response = ask("Lamb tagine");

        assertThat(response.statusCode()).isEqualTo(503);
    }

    // helpers

    private HttpResponse<String> ask(String dish) throws Exception {
        return api.post("/api/wine/pairing/ask", """
                { "dish": "%s" }
                """.formatted(dish));
    }

    private GuideLabel label(String region) {
        return new GuideLabel("Askland", region, List.of("RED"), "Syrah", "Fresh", "Old vines",
                "AI text", "Old vines",
                List.of(new GuideProducer("Ridge Estate", "The red", 10, 15)));
    }
}