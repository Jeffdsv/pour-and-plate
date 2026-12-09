package se.svent.tasting.wine;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import se.svent.tasting.currency.CurrencyCode;
import se.svent.tasting.currency.ExchangeRateService;
import se.svent.tasting.wine.GemsResponse.GemProducer;
import se.svent.tasting.wine.GemsResponse.GemRegion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.Locale;
import java.util.Objects;

// finds wine gems by colour, country, grape and budget
@Service
public class WineGemService {

    private final JdbcTemplate jdbc;
    private final ExchangeRateService rates;

    public WineGemService(JdbcTemplate jdbc, ExchangeRateService rates) {
        this.jdbc = jdbc;
        this.rates = rates;
    }

    public GemsResponse find(WineColour colour, String country, String grape,
                             BigDecimal maxPrice, CurrencyCode currency) {
        // one rate lookup for the whole page instead of one per price
        BigDecimal perEur = rates.perEur(currency);
        BigDecimal budgetEur = maxPrice == null ? null : rates.toEur(maxPrice, currency);

        Map<Long, List<GemProducer>> producers = producersByRegion(colour, budgetEur, perEur);

        // only the filters that were sent are added to the query
        StringBuilder sql = new StringBuilder("""
                SELECT id, country, name, colours, grapes, style, look_for, why, tag,
                       image_url, image_credit, source
                FROM wine_region
                WHERE 1 = 1
                """);
        List<Object> args = new ArrayList<>();
        if (colour != null) {
            sql.append(" AND ? = ANY (colours)");
            args.add(colour.name());
        }
        if (country != null && !country.isBlank()) {
            sql.append(" AND lower(country) = lower(?)");
            args.add(country.trim());
        }
        if (grape != null && !grape.isBlank()) {
            sql.append(" AND grapes ILIKE ?");
            args.add("%" + grape.trim() + "%");
        }
        sql.append(" ORDER BY country, name");

        List<GemRegion> regions = jdbc.query(sql.toString(), (rs, row) -> new GemRegion(
                rs.getLong("id"),
                rs.getString("country"),
                rs.getString("name"),
                List.of((String[]) rs.getArray("colours").getArray()),
                rs.getString("grapes"),
                rs.getString("style"),
                rs.getString("look_for"),
                rs.getString("why"),
                rs.getString("tag"),
                rs.getString("image_url"),
                rs.getString("image_credit"),
                rs.getString("source"),
                producers.getOrDefault(rs.getLong("id"), List.of())), args.toArray());

        // with a budget a region needs at least one producer with a known price that fits
        List<GemRegion> shown = regions.stream()
                .filter(r -> budgetEur == null || r.producers().stream().anyMatch(p -> p.priceMin() != null))
                .toList();

        return new GemsResponse(currency, shown);
    }


    // the regions the guide talked about, in the order it mentioned them
    public List<GemRegion> byNames(List<String> names, CurrencyCode currency) {
        Map<String, GemRegion> all = new HashMap<>();
        for (GemRegion region : find(null, null, null, null, currency).gems()) {
            all.put(region.region().toLowerCase(Locale.ROOT), region);
        }
        return names.stream()
                .map(name -> all.get(name.toLowerCase(Locale.ROOT)))
                .filter(Objects::nonNull)
                .toList();
    }

    // all producers grouped by region, cheapest first and unknown prices last
    // only producers of the picked colour, and producers over the budget are left out
    private Map<Long, List<GemProducer>> producersByRegion(WineColour colour, BigDecimal budgetEur, BigDecimal perEur) {
        Map<Long, List<GemProducer>> byRegion = new HashMap<>();

        StringBuilder sql = new StringBuilder("""
                SELECT region_id, name, note, price_min_eur, price_max_eur, source
                FROM wine_producer
                """);
        List<Object> args = new ArrayList<>();
        if (colour != null) {
            sql.append(" WHERE ? = ANY (colours)");
            args.add(colour.name());
        }
        sql.append(" ORDER BY price_min_eur NULLS LAST, name");

        jdbc.query(sql.toString(), rs -> {
            BigDecimal min = rs.getBigDecimal("price_min_eur");
            boolean overBudget = budgetEur != null && min != null && min.compareTo(budgetEur) > 0;
            if (!overBudget) {
                GemProducer producer = new GemProducer(
                        rs.getString("name"),
                        rs.getString("note"),
                        inCurrency(min, perEur),
                        inCurrency(rs.getBigDecimal("price_max_eur"), perEur),
                        rs.getString("source"));
                byRegion.computeIfAbsent(rs.getLong("region_id"), id -> new ArrayList<>()).add(producer);
            }
        }, args.toArray());
        return byRegion;
    }

    // a euro price in the users currency, rounded to whole units, empty stays empty
    private BigDecimal inCurrency(BigDecimal eur, BigDecimal perEur) {
        return eur == null ? null : eur.multiply(perEur).setScale(0, RoundingMode.HALF_UP);
    }
}