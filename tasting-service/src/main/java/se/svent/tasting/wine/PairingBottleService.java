package se.svent.tasting.wine;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import se.svent.tasting.currency.CurrencyCode;
import se.svent.tasting.currency.ExchangeRateService;
import se.svent.tasting.wine.BottleAnswer.BottleSuggestion;
import se.svent.tasting.wine.BottleFinderService.FoundBottles;
import se.svent.tasting.wine.PairingBottles.Bottle;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

// reads and saves the real bottles for a suggested wine
@Service
public class PairingBottleService {

    private static final int MAX_BOTTLES = 3;
    // the biggest number that fits in NUMERIC(6, 2)
    private static final BigDecimal MAX_PRICE = new BigDecimal("9999.99");

    // the wine a bottle search is about, dish is what we tell the ai, hint is the producers we already have
    public record Wine(long pairingId, String style, String dish, String hint) {
    }

    private final JdbcTemplate jdbc;
    private final ExchangeRateService rates;

    public PairingBottleService(JdbcTemplate jdbc, ExchangeRateService rates) {
        this.jdbc = jdbc;
        this.rates = rates;
    }

    // the suggested wine with this rank for this kind
    public Wine wine(long kindId, int rank) {
        List<Wine> found = jdbc.query("""
                SELECT p.id, p.style, k.name AS kind_name, d.name AS dish_name,
                       (SELECT string_agg(w.name, ', ') FROM wine_producer w WHERE w.region_id = p.region_id) AS hint
                FROM food_pairing p
                JOIN food_kind k ON k.id = p.kind_id
                LEFT JOIN food_dish d ON d.id = k.dish_id
                WHERE p.kind_id = ? AND p.rank = ?
                """, (rs, row) -> {
            // a curated kind reads like Oysters (Seafood), a typed dish is just its name
            String dish = rs.getString("dish_name") == null
                    ? rs.getString("kind_name")
                    : rs.getString("kind_name") + " (" + rs.getString("dish_name") + ")";
            return new Wine(rs.getLong("id"), rs.getString("style"), dish,
                    Objects.requireNonNullElse(rs.getString("hint"), ""));
        }, kindId, rank);
        if (found.isEmpty()) {
            throw new IllegalArgumentException("unknown wine");
        }
        return found.get(0);
    }

    // bottles we already saved for this wine, mode and market, empty when there are none yet
    public Optional<PairingBottles> saved(long pairingId, BottleMode mode, BottleMarket market, CurrencyCode currency) {
        List<Bottle> bottles = jdbc.query("""
                SELECT rank, producer, wine, country, region, price_eur, why, source_url, source
                FROM food_bottle
                WHERE pairing_id = ? AND mode = ? AND market = ?
                ORDER BY rank
                """, (rs, row) -> new Bottle(
                rs.getInt("rank"),
                rs.getString("producer"),
                rs.getString("wine"),
                rs.getString("country"),
                rs.getString("region"),
                rates.fromEur(rs.getBigDecimal("price_eur"), currency),
                rs.getString("why"),
                rs.getString("source_url"),
                site(rs.getString("source_url")),
                rs.getString("source")), pairingId, mode.name(), market.name());
        return bottles.isEmpty() ? Optional.empty() : Optional.of(new PairingBottles(mode, market, currency, true, bottles));
    }

    // checks what the ai found and saves the bottles that pass, then reads them back
    @Transactional
    public PairingBottles save(Wine wine, BottleMode mode, BottleMarket market, FoundBottles found, CurrencyCode currency) {
        // the links the search really cited, a bottle must point to one of them
        Set<String> sources = found.sources().stream().map(this::withoutSlash).collect(Collectors.toSet());
        List<BottleSuggestion> suggestions = found.answer().bottles() == null ? List.of() : found.answer().bottles();

        List<BottleSuggestion> clean = new ArrayList<>();
        for (BottleSuggestion bottle : suggestions) {
            if (bottle == null) {
                continue;
            }
            String producer = cut(bottle.producer(), 120);
            String name = cut(bottle.wine(), 160);
            String why = cut(bottle.why(), 300);
            String url = cut(bottle.sourceUrl(), 500);

            // a bottle without a name, a reason or a link we can trust is left out
            boolean trusted = url.startsWith("https://") && sources.contains(withoutSlash(url));
            boolean duplicate = clean.stream().anyMatch(c ->
                    c.producer().equalsIgnoreCase(producer) && c.wine().equalsIgnoreCase(name));
            if (producer.isEmpty() || name.isEmpty() || why.isEmpty() || !trusted || duplicate) {
                continue;
            }
            clean.add(new BottleSuggestion(producer, name, cut(bottle.country(), 80), cut(bottle.region(), 120),
                    bottle.price(), bottle.currency(), why, url));
            if (clean.size() == MAX_BOTTLES) {
                break;
            }
        }

        // nothing we can trust, so nothing is saved and the page says so
        if (clean.isEmpty()) {
            return new PairingBottles(mode, market, currency, true, List.of());
        }

        for (int i = 0; i < clean.size(); i++) {
            BottleSuggestion bottle = clean.get(i);
            jdbc.update("""
                    INSERT INTO food_bottle (pairing_id, mode, market, rank, producer, wine, country, region,
                                             price_eur, why, source_url, source)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'AI')
                    ON CONFLICT (pairing_id, mode, market, rank) DO NOTHING
                    """,
                    wine.pairingId(), mode.name(), market.name(), i + 1, bottle.producer(), bottle.wine(),
                    emptyToNull(bottle.country()), emptyToNull(bottle.region()),
                    priceEur(bottle.price(), bottle.currency()), bottle.why(), bottle.sourceUrl());
        }
        return saved(wine.pairingId(), mode, market, currency)
                .orElse(new PairingBottles(mode, market, currency, true, List.of()));
    }

    // a price in the currency of the source turned into euros with our own rates, unknown or silly prices become empty
    private BigDecimal priceEur(double price, String currency) {
        if (Double.isNaN(price) || price <= 0 || currency == null) {
            return null;
        }
        CurrencyCode code;
        try {
            code = CurrencyCode.valueOf(currency.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
        BigDecimal eur = rates.toEur(BigDecimal.valueOf(price), code);
        return eur.compareTo(MAX_PRICE) > 0 || eur.signum() <= 0 ? null : eur;
    }

    // the short name of the site, like decanter.com
    private String site(String url) {
        try {
            String host = URI.create(url).getHost();
            return host == null ? url : host.replaceFirst("^www\\.", "");
        } catch (IllegalArgumentException e) {
            return url;
        }
    }

    // the same link with or without a slash at the end counts as the same
    private String withoutSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    // trims the text and cuts it so it fits the column
    private String cut(String text, int max) {
        if (text == null) {
            return "";
        }
        String trimmed = text.strip();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max).strip();
    }

    private String emptyToNull(String text) {
        return text.isEmpty() ? null : text;
    }
}