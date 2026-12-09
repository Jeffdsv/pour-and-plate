package se.svent.tasting.wine;

import org.junit.jupiter.api.Test;
import se.svent.tasting.wine.GuideAnswer.GuideLabel;
import se.svent.tasting.wine.GuideAnswer.GuideProducer;
import se.svent.tasting.wine.GuideLabelCleaner.CleanLabel;
import se.svent.tasting.wine.GuideLabelCleaner.CleanProducer;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// plain unit test, no spring and no database, checks that bad ai answers are cleaned
class GuideLabelCleanerTest {

    private final GuideLabelCleaner cleaner = new GuideLabelCleaner();

    // Red and rosé are fixed, pink is removed, a tag with odd capitals is matched
    @Test
    void fixesColoursAndTag() {
        List<CleanLabel> clean = cleaner.clean(List.of(
                label("Test Valley", List.of("Red", " rosé ", "pink"), "old VINES", List.of())));

        assertThat(clean.get(0).colours()).containsExactly("RED", "ROSE");
        assertThat(clean.get(0).tag()).isEqualTo("Old vines");
    }

    // a tag we dont have becomes hidden region
    @Test
    void unknownTag_becomesHiddenRegion() {
        List<CleanLabel> clean = cleaner.clean(List.of(
                label("Test Valley", List.of("RED"), "Super gem", List.of())));

        assertThat(clean.get(0).tag()).isEqualTo("Hidden region");
    }

    // no valid colour or no region name means the label is thrown away
    @Test
    void dropsLabelsThatCantBeShown() {
        List<CleanLabel> clean = cleaner.clean(List.of(
                label("Test Valley", List.of("PINK"), "Old vines", List.of()),
                label("", List.of("RED"), "Old vines", List.of())));

        assertThat(clean).isEmpty();
    }

    // 0 means unknown, a range the wrong way round is turned around
    @Test
    void fixesPrices() {
        List<CleanLabel> clean = cleaner.clean(List.of(
                label("Test Valley", List.of("RED"), "Old vines", List.of(
                        new GuideProducer("Unknown Estate", "", 0, 0),
                        new GuideProducer("Mixed Estate", "", 20, 12)))));

        CleanProducer unknown = clean.get(0).producers().get(0);
        assertThat(unknown.priceMinEur()).isNull();
        assertThat(unknown.priceMaxEur()).isNull();

        CleanProducer mixed = clean.get(0).producers().get(1);
        assertThat(mixed.priceMinEur()).isEqualByComparingTo(new BigDecimal("12"));
        assertThat(mixed.priceMaxEur()).isEqualByComparingTo(new BigDecimal("20"));
    }

    // long texts are cut to fit the column and only three labels are kept
    @Test
    void cutsLongTextAndKeepsThreeLabels() {
        GuideLabel longWhy = new GuideLabel("Testland", "Long Valley", List.of("RED"), "Syrah",
                "", "", "x".repeat(1000), "Old vines", List.of());

        List<CleanLabel> clean = cleaner.clean(List.of(
                longWhy,
                label("Two", List.of("RED"), "Old vines", List.of()),
                label("Three", List.of("RED"), "Old vines", List.of()),
                label("Four", List.of("RED"), "Old vines", List.of())));

        assertThat(clean).hasSize(3);
        assertThat(clean.get(0).why()).hasSize(400);
    }

    // a short way to make a label for the tests
    private GuideLabel label(String region, List<String> colours, String tag, List<GuideProducer> producers) {
        return new GuideLabel("Testland", region, colours, "Syrah", "Fresh", "Old vines", "Worth it", tag, producers);
    }
}