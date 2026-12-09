package se.svent.tasting.wine;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

// the form haiku fills in, the backend checks every field before it is saved or shown
public record GuideAnswer(
        @JsonPropertyDescription("A short friendly answer to the user in plain text, at most three sentences")
        String reply,

        @JsonPropertyDescription("Exactly three different wine regions to show as labels, empty only if the question is not about finding wine")
        List<GuideLabel> labels) {

    // one wine label, the same parts as a row in wine_region
    public record GuideLabel(
            @JsonPropertyDescription("Country in English, like Spain")
            String country,

            @JsonPropertyDescription("Region name in English, like Sierra de Gredos. Use the exact name if the region is in the known list")
            String region,

            @JsonPropertyDescription("One or more of RED, WHITE, ROSE, SPARKLING, ORANGE")
            List<String> colours,

            @JsonPropertyDescription("The main grapes, like Garnacha, Syrah")
            String grapes,

            @JsonPropertyDescription("How the wines taste, a few words")
            String style,

            @JsonPropertyDescription("What to look for on the bottle or in the shop, one sentence")
            String lookFor,

            @JsonPropertyDescription("Why this region is worth trying, one sentence a beginner understands")
            String why,

            @JsonPropertyDescription("Exactly one of: Entry wine, top rated estate / Hidden region / Old vines / Forgotten grape / Revived region")
            String tag,

            @JsonPropertyDescription("One to three producers worth looking for in this region")
            List<GuideProducer> producers) {
    }

    // a producer and what their entry bottle usually costs
    public record GuideProducer(
            @JsonPropertyDescription("Producer or estate name")
            String name,

            @JsonPropertyDescription("Which wine to try from them, a few words")
            String note,

            @JsonPropertyDescription("Usual lowest price of the entry bottle in euros, 0 if unknown")
            double priceMinEur,

            @JsonPropertyDescription("Usual highest price of the entry bottle in euros, 0 if unknown")
            double priceMaxEur) {
    }
}