package se.svent.tasting.collection;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

// the form haiku fills in with the places it found, the backend checks every field before it is saved
public record CollectionAnswer(
        @JsonPropertyDescription("The places the articles recommend, best first, at most ten")
        List<FoundPlace> places) {

    // one place and the article that recommends it
    public record FoundPlace(
            @JsonPropertyDescription("The name of the restaurant, cafe or bar exactly as the article writes it")
            String name,

            @JsonPropertyDescription("The street address and area if the article gives it, otherwise empty")
            String address,

            @JsonPropertyDescription("Why it belongs in the list, one short sentence in your own words, never copied")
            String note,

            @JsonPropertyDescription("The link of the article this place came from, exactly as in the source list")
            String sourceUrl,

            @JsonPropertyDescription("The date the article was written as yyyy-mm-dd, empty if the article shows no date")
            String sourceDate) {
    }
}