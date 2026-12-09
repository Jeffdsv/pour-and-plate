package se.svent.tasting.wine;

import org.springframework.stereotype.Component;
import se.svent.tasting.wine.GuideAnswer.GuideLabel;
import se.svent.tasting.wine.GuideAnswer.GuideProducer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

// checks and cleans what haiku wrote, so only values that fit the database are saved or shown
@Component
public class GuideLabelCleaner {

    private static final Set<String> COLOURS = Set.of("RED", "WHITE", "ROSE", "SPARKLING", "ORANGE");
    private static final List<String> TAGS = List.of(
            "Entry wine, top rated estate", "Hidden region", "Old vines", "Forgotten grape", "Revived region");
    private static final String DEFAULT_TAG = "Hidden region";
    private static final int MAX_LABELS = 3;
    private static final int MAX_PRODUCERS = 3;
    // the biggest number that fits in NUMERIC(6, 2)
    private static final double MAX_PRICE = 9999.99;

    // a label that passed every check, unknown prices are null
    public record CleanLabel(String country, String region, List<String> colours, String grapes,
                             String style, String lookFor, String why, String tag,
                             List<CleanProducer> producers) {
    }

    public record CleanProducer(String name, String note, BigDecimal priceMinEur, BigDecimal priceMaxEur) {
    }

    // at most three labels, broken ones and duplicates are left out
    public List<CleanLabel> clean(List<GuideLabel> labels) {
        if (labels == null) {
            return List.of();
        }
        List<CleanLabel> result = new ArrayList<>();
        for (GuideLabel label : labels) {
            CleanLabel clean = cleanLabel(label);
            boolean duplicate = clean != null
                    && result.stream().anyMatch(r -> r.region().equalsIgnoreCase(clean.region()));
            if (clean != null && !duplicate) {
                result.add(clean);
            }
            if (result.size() == MAX_LABELS) {
                break;
            }
        }
        return result;
    }

    private CleanLabel cleanLabel(GuideLabel label) {
        if (label == null) {
            return null;
        }
        String country = cut(label.country(), 80);
        String region = cut(label.region(), 120);
        List<String> colours = colours(label.colours());

        // a label without a place or a colour cant be shown on the page
        if (country.isEmpty() || region.isEmpty() || colours.isEmpty()) {
            return null;
        }

        String grapes = cut(label.grapes(), 200);
        return new CleanLabel(
                country,
                region,
                colours,
                grapes.isEmpty() ? "Various grapes" : grapes,
                emptyToNull(cut(label.style(), 300)),
                emptyToNull(cut(label.lookFor(), 300)),
                cut(label.why(), 400),
                tag(label.tag()),
                producers(label.producers()));
    }

    // Red, red and rosé become RED and ROSE, colours we dont know are removed
    private List<String> colours(List<String> colours) {
        if (colours == null) {
            return List.of();
        }
        return colours.stream()
                .filter(Objects::nonNull)
                .map(c -> c.strip().toUpperCase(Locale.ROOT).replace("É", "E"))
                .filter(COLOURS::contains)
                .distinct()
                .toList();
    }

    // one of our five tags whatever the capitals, anything else becomes hidden region
    private String tag(String tag) {
        if (tag == null) {
            return DEFAULT_TAG;
        }
        return TAGS.stream()
                .filter(t -> t.equalsIgnoreCase(tag.strip()))
                .findFirst()
                .orElse(DEFAULT_TAG);
    }

    private List<CleanProducer> producers(List<GuideProducer> producers) {
        if (producers == null) {
            return List.of();
        }
        List<CleanProducer> result = new ArrayList<>();
        for (GuideProducer producer : producers) {
            if (producer == null) {
                continue;
            }
            String name = cut(producer.name(), 120);
            boolean duplicate = result.stream().anyMatch(r -> r.name().equalsIgnoreCase(name));
            if (!name.isEmpty() && !duplicate) {
                BigDecimal min = price(producer.priceMinEur());
                BigDecimal max = price(producer.priceMaxEur());

                // a range the wrong way round is turned around so the database accepts it
                if (min != null && max != null && min.compareTo(max) > 0) {
                    BigDecimal lower = max;
                    max = min;
                    min = lower;
                }
                result.add(new CleanProducer(name, emptyToNull(cut(producer.note(), 300)), min, max));
            }
            if (result.size() == MAX_PRODUCERS) {
                break;
            }
        }
        return result;
    }

    // zero, negative or silly prices mean we dont know the price
    private BigDecimal price(double eur) {
        if (Double.isNaN(eur) || eur <= 0 || eur > MAX_PRICE) {
            return null;
        }
        return BigDecimal.valueOf(eur).setScale(2, RoundingMode.HALF_UP);
    }

    // trims the text and cuts it so it fits the column, empty stays empty
    private String cut(String text, int max) {
        if (text == null) {
            return "";
        }
        String trimmed = text.strip();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max).strip();
    }

    private String emptyToNull(String text) {
        return text.isEmpty() ? null : text;
    }
}