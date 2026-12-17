package se.svent.tasting.wine;

import se.svent.tasting.currency.CurrencyCode;

import java.math.BigDecimal;
import java.util.List;

// three real bottles for one suggested wine, prices already in the users currency
// searched is false when nothing is saved yet and the user has not asked for a search
public record PairingBottles(BottleMode mode, BottleMarket market, CurrencyCode currency, boolean searched,
                             List<Bottle> bottles) {

    // one bottle, site is the short name of the review site like decanter.com
    public record Bottle(int rank, String producer, String wine, String country, String region,
                         BigDecimal price, String why, String sourceUrl, String site, String source) {
    }
}