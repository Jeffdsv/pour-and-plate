package se.svent.tasting.currency;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

// turns euro prices into the users currency and back, with rates from the european central bank
@Service
public class ExchangeRateService {

    private static final Logger log = LoggerFactory.getLogger(ExchangeRateService.class);

    private final JdbcTemplate jdbc;
    private final RestClient frankfurter;

    public ExchangeRateService(JdbcTemplate jdbc, @Value("${app.exchange-rates.url}") String url) {
        this.jdbc = jdbc;
        this.frankfurter = RestClient.create(url);
    }

    // how many of this currency one euro buys, like 11 for SEK
    public BigDecimal perEur(CurrencyCode currency) {
        if (currency == CurrencyCode.EUR) {
            return BigDecimal.ONE;
        }
        return jdbc.queryForObject("SELECT per_eur FROM exchange_rate WHERE currency = ?",
                BigDecimal.class, currency.name());
    }

    // a euro price shown in the users currency, rounded to whole units, empty stays empty
    public BigDecimal fromEur(BigDecimal eur, CurrencyCode currency) {
        if (eur == null) {
            return null;
        }
        return eur.multiply(perEur(currency)).setScale(0, RoundingMode.HALF_UP);
    }

    // a budget in the users currency turned into euros, so it can be compared with the prices in the database
    public BigDecimal toEur(BigDecimal amount, CurrencyCode currency) {
        return amount.divide(perEur(currency), 2, RoundingMode.HALF_UP);
    }

    // fetches new rates when the app starts and every morning, the old rates stay if it fails
    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 0 6 * * *", zone = "Europe/Stockholm")
    public void refresh() {
        String symbols = Arrays.stream(CurrencyCode.values())
                .filter(c -> c != CurrencyCode.EUR)
                .map(Enum::name)
                .collect(Collectors.joining(","));
        try {
            FrankfurterAnswer answer = frankfurter.get()
                    .uri("/v1/latest?base=EUR&symbols={symbols}", symbols)
                    .retrieve()
                    .body(FrankfurterAnswer.class);

            // insert a new rate, or update it if the currency is already there
            answer.rates().forEach((code, rate) -> jdbc.update("""
                    INSERT INTO exchange_rate (currency, per_eur, updated_at) VALUES (?, ?, now())
                    ON CONFLICT (currency) DO UPDATE SET per_eur = EXCLUDED.per_eur, updated_at = now()
                    """, code, rate));
            log.info("exchange rates updated for {}", answer.date());
        } catch (RuntimeException e) {
            log.warn("could not fetch exchange rates, keeping the old ones: {}", e.getMessage());
        }
    }

    // the parts of the frankfurter answer we use, like {"date":"2026-12-09","rates":{"SEK":11.02}}
    record FrankfurterAnswer(String date, Map<String, BigDecimal> rates) {
    }
}