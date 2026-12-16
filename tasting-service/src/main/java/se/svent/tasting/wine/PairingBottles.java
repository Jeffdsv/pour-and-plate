package se.svent.tasting.wine;

import se.svent.tasting.currency.CurrencyCode;

import java.math.BigDecimal;
import java.util.List;

// three real bottles for one suggested wine, prices already in the users currency
public record PairingBottles(BottleMode mode, BottleMarket market, CurrencyCode currency, List<Bottle> bottles) {

    // one bottle, site is the short name of the review site like decanter.com
    public record Bottle(int rank, String producer, String wine, String country, String region,
                         BigDecimal price, String why, String sourceUrl, String site, String source) {
    }
}