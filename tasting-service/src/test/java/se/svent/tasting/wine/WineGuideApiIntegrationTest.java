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

import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// tests the guide endpoint with a fake guide, so claude is never called and no credits are used
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.admin.password=test-password", "app.ai.api-key=test-key"})
@Import(TestcontainersConfiguration.class)
class WineGuideApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    // the fake guide, each test decides what it answers
    @MockitoBean
    private WineGuideService guide;

    private ApiClient api;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.update("UPDATE exchange_rate SET per_eur = 11 WHERE currency = 'SEK'");
        jdbc.update("UPDATE app_user SET currency = 'SEK' WHERE username = 'svent'");
        jdbc.update("DELETE FROM ai_guide_usage");
        jdbc.update("DELETE FROM wine_region WHERE country = 'Testland'");

        // one region of my own, the guide must never change it
        jdbc.update("""
                INSERT INTO wine_region (country, name, colours, grapes, why, tag)
                VALUES ('Testland', 'Test Valley', ARRAY['RED'], 'Syrah', 'My own text', 'Old vines')
                """);

        api = new ApiClient(port);
        assertThat(api.login("svent", "test-password").statusCode()).isEqualTo(200);
    }

    // a region we dont have is saved with source AI and shown with the price in kronor
    @Test
    void newRegion_isSavedAsAi() throws Exception {
        when(guide.ask(anyString(), any(), any(), any())).thenReturn(answer(label("Test Ridge")));

        HttpResponse<String> response = ask();
        assertThat(response.statusCode()).isEqualTo(200);

        String region = JsonPath.read(response.body(), "$.gems[0].region");
        assertThat(region).isEqualTo("Test Ridge");
        // 10 euros with the rate 11 is 110 kr
        Integer price = JsonPath.read(response.body(), "$.gems[0].producers[0].priceMin");
        assertThat(price).isEqualTo(110);

        String source = jdbc.queryForObject(
                "SELECT source FROM wine_region WHERE name = 'Test Ridge'", String.class);
        assertThat(source).isEqualTo("AI");
    }

    // a region we already have keeps its own text, only the new producer is added
    @Test
    void existingRegion_isNotOverwritten() throws Exception {
        // other capitals on purpose, it should still find my region
        when(guide.ask(anyString(), any(), any(), any())).thenReturn(answer(label("test valley")));

        HttpResponse<String> response = ask();

        String region = JsonPath.read(response.body(), "$.gems[0].region");
        assertThat(region).isEqualTo("Test Valley");

        String why = jdbc.queryForObject(
                "SELECT why FROM wine_region WHERE name = 'Test Valley'", String.class);
        assertThat(why).isEqualTo("My own text");

        String producerSource = jdbc.queryForObject("""
                SELECT p.source FROM wine_producer p JOIN wine_region r ON r.id = p.region_id
                WHERE r.name = 'Test Valley'
                """, String.class);
        assertThat(producerSource).isEqualTo("AI");
    }

    // at the daily limit the answer is 429 and the guide is never asked
    @Test
    void limitReached_returns429() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Stockholm"));
        jdbc.update("""
                INSERT INTO ai_guide_usage (user_id, day, questions)
                SELECT id, ?, 40 FROM app_user WHERE username = 'svent'
                """, today);

        HttpResponse<String> response = ask();

        assertThat(response.statusCode()).isEqualTo(429);
        verify(guide, never()).ask(anyString(), any(), any(), any());
    }

    // when claude fails the user gets 503 instead of a crash
    @Test
    void claudeFails_returns503() throws Exception {
        when(guide.ask(anyString(), any(), any(), any())).thenThrow(new AnthropicException("claude is down"));

        HttpResponse<String> response = ask();

        assertThat(response.statusCode()).isEqualTo(503);
    }

    // a history message over 2000 characters is refused
    @Test
    void tooLongHistory_returns400() throws Exception {
        HttpResponse<String> response = api.post("/api/wine/guide", """
                { "message": "A red?", "history": [ { "role": "user", "text": "%s" } ] }
                """.formatted("x".repeat(2001)));

        assertThat(response.statusCode()).isEqualTo(400);
    }

    // helpers

    private HttpResponse<String> ask() throws Exception {
        return api.post("/api/wine/guide", """
                { "message": "A red wine?", "history": [] }
                """);
    }

    private GuideAnswer answer(GuideLabel label) {
        return new GuideAnswer("Try these", List.of(label));
    }

    private GuideLabel label(String region) {
        return new GuideLabel("Testland", region, List.of("RED"), "Syrah", "Fresh", "Old vines",
                "AI text", "Old vines",
                List.of(new GuideProducer("Ridge Estate", "The red", 10, 15)));
    }
}