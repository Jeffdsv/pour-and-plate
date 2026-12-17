package se.svent.tasting.wine;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

// the bottles haiku found, the backend checks every field and every link before anything is saved
public record BottleAnswer(
        @JsonPropertyDescription("Up to three real bottles from the answer, best first")
        List<BottleSuggestion> bottles) {

    // one bottle and the review it came from
    public record BottleSuggestion(
            @JsonPropertyDescription("Producer or estate name")
            String producer,

            @JsonPropertyDescription("The name of the wine, like Chablis Premier Cru Vaillons")
            String wine,

            @JsonPropertyDescription("Country in English")
            String country,

            @JsonPropertyDescription("Region in English")
            String region,

            @JsonPropertyDescription("The price per bottle exactly as the source gives it, 0 if no source gives a price")
            double price,

            @JsonPropertyDescription("The currency of that price, one of SEK, EUR, USD, NOK, DKK, GBP")
            String currency,

            @JsonPropertyDescription("Why it is good with this dish, one short sentence a beginner understands")
            String why,

            @JsonPropertyDescription("The link of the review this bottle came from, exactly as in the source list")
            String sourceUrl) {
    }
}