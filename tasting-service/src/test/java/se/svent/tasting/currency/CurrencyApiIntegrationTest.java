package se.svent.tasting.currency;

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

import java.math.BigDecimal;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

// checks that a user can pick a currency and that prices are converted right
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.admin.password=test-password")
@Import(TestcontainersConfiguration.class)
class CurrencyApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ExchangeRateService rates;

    private ApiClient api;

    @BeforeEach
    void setUp() throws Exception {
        // a fixed rate so the math is the same every run, the real one changes every day
        jdbc.update("UPDATE exchange_rate SET per_eur = 11 WHERE currency = 'SEK'");
        // every test starts in kronor
        jdbc.update("UPDATE app_user SET currency = 'SEK' WHERE username = 'svent'");

        api = new ApiClient(port);
        assertThat(api.login("svent", "test-password").statusCode()).isEqualTo(200);
    }

    // a user who never picked a currency sees kronor
    @Test
    void me_startsInSek() throws Exception {
        HttpResponse<String> me = api.get("/api/auth/me");

        String currency = JsonPath.read(me.body(), "$.currency");
        assertThat(currency).isEqualTo("SEK");
    }

    // changing currency is saved and shows up in me afterwards
    @Test
    void changeCurrency_isSaved() throws Exception {
        HttpResponse<String> changed = api.put("/api/users/me/currency", """
                { "currency": "EUR" }
                """);
        assertThat(changed.statusCode()).isEqualTo(200);

        HttpResponse<String> me = api.get("/api/auth/me");
        String currency = JsonPath.read(me.body(), "$.currency");
        assertThat(currency).isEqualTo("EUR");
    }

    // a currency we dont support gives 400 and nothing changes
    @Test
    void unknownCurrency_returns400() throws Exception {
        HttpResponse<String> response = api.put("/api/users/me/currency", """
                { "currency": "XYZ" }
                """);
        assertThat(response.statusCode()).isEqualTo(400);

        HttpResponse<String> me = api.get("/api/auth/me");
        String currency = JsonPath.read(me.body(), "$.currency");
        assertThat(currency).isEqualTo("SEK");
    }

    // 20 euros with the rate 11 is 220 kronor, euros stay the same
    @Test
    void fromEur_convertsAndRounds() {
        assertThat(rates.fromEur(new BigDecimal("20"), CurrencyCode.SEK)).isEqualByComparingTo("220");
        assertThat(rates.fromEur(new BigDecimal("20"), CurrencyCode.EUR)).isEqualByComparingTo("20");
    }

    // a wine with no known price stays without price, the label shows price not available
    @Test
    void fromEur_unknownPrice_staysEmpty() {
        assertThat(rates.fromEur(null, CurrencyCode.SEK)).isNull();
    }

    // a budget of 300 kronor is 27.27 euros, used when filtering wines by price
    @Test
    void toEur_convertsBudget() {
        assertThat(rates.toEur(new BigDecimal("300"), CurrencyCode.SEK)).isEqualByComparingTo("27.27");
    }
}