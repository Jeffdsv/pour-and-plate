package se.svent.tasting.wine;

import se.svent.tasting.currency.CurrencyCode;

import java.math.BigDecimal;
import java.util.List;

// what the gems page gets, all prices are already in the users currency
public record GemsResponse(CurrencyCode currency, List<GemRegion> gems) {

    // one wine label on the page
    public record GemRegion(Long id, String country, String region, List<String> colours,
                            String grapes, String style, String lookFor, String why, String tag,
                            String imageUrl, String imageCredit, String source,
                            List<GemProducer> producers) {
    }

    // a producer worth looking for, prices are empty when we dont know them
    public record GemProducer(String name, String note, BigDecimal priceMin, BigDecimal priceMax,
                              String source) {
    }
}