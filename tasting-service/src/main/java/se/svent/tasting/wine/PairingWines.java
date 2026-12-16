package se.svent.tasting.wine;

import se.svent.tasting.currency.CurrencyCode;
import se.svent.tasting.wine.GemsResponse.GemRegion;

import java.util.List;

// the wines for one kind of dish, best match first
public record PairingWines(Long kindId, String dish, String kind, CurrencyCode currency,
                           List<PairingWine> wines) {

    // rank 1 is the best match, region is the gem label and empty when none fits
    public record PairingWine(int rank, String style, String colour, String why, String source,
                              GemRegion region) {
    }
}