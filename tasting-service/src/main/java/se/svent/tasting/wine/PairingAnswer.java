package se.svent.tasting.wine;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import se.svent.tasting.wine.GuideAnswer.GuideLabel;

import java.util.List;

// the form haiku fills in for a dish, the backend checks every field before it is saved
public record PairingAnswer(
        @JsonPropertyDescription("Exactly three wines for the dish, best match first, empty if the message is not about food")
        List<PairingSuggestion> wines) {

    // one wine for the dish, the region to buy it from and the article that recommends it
    public record PairingSuggestion(
            @JsonPropertyDescription("The wine style or grape, a few words, like Dry Riesling or Barolo")
            String style,

            @JsonPropertyDescription("Exactly one of RED, WHITE, ROSE, SPARKLING, ORANGE")
            String colour,

            @JsonPropertyDescription("Why it works with this dish, one short sentence a beginner understands, in your own words")
            String why,

            @JsonPropertyDescription("The wine region to buy this wine from")
            GuideLabel region,

            @JsonPropertyDescription("The link of the article or review this pairing came from, exactly as in the source list")
            String sourceUrl) {
    }
}