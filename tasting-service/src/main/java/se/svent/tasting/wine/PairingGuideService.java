package se.svent.tasting.wine;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.TextBlock;
import com.anthropic.models.messages.WebSearchTool20250305;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// asks haiku which wines go with a dish, in the same two steps as the wine guide, always with sources
@Service
public class PairingGuideService {

    // the trusted wine sites plus wine folly, which writes a lot about food and wine
    private static final List<String> SITES = sites();

    private static final String RESEARCH_PROMPT = """
            You are a friendly sommelier in a Swedish wine app for beginners.
            The user tells you a dish. Suggest exactly three wines for it: the best match first,
            then one that also works, then one that could work.
            %s
            Always search the web and only suggest pairings that an article or review you found recommends.
            For each wine give the style or grape, the colour, one short sentence in your own words on why
            it works with this dish, and one wine region to buy it from.
            Use a region from the known list below when one fits well.
            Aim for bottles around 15 to 30 euros. Never mention scores or points from the reviews.
            If the message is not a dish or food, say so briefly and suggest no wines.
            Keep the whole answer short, at most about 150 words.

            Known regions:
            %s
            """;

    private static final String FORMAT_PROMPT = """
            Turn the sommelier answer below into the requested format.
            Keep the facts from the answer and do not add new wines, regions or producers.
            Keep the order, best match first.
            Write every why in your own words, never copy sentences from the sources.
            Write the region name alone, like Morgon, without the wider area in brackets.
            If the region is in the known list, use exactly the name from the list.
            Write prices in euros, or 0 when the answer gives no price.
            The sourceUrl of each wine must be exactly one of the source links below, the one the
            pairing came from. Leave out a wine that has no source link.

            Known regions:
            %s

            Source links:
            %s
            """;

    // what the search found and every link the answer was built on
    public record FoundPairing(PairingAnswer answer, Set<String> sources) {
    }

    private final AnthropicClient claude;
    private final WineGuideService guide;
    private final String model;

    public PairingGuideService(AnthropicClient claude, WineGuideService guide, @Value("${app.ai.model}") String model) {
        this.claude = claude;
        this.guide = guide;
        this.model = model;
    }

    // three wines for one dish, SUGGESTED is any colour, WHITE and RED only that colour
    public FoundPairing ask(String dish, WinePreference preference) {
        // the same list of our regions as the wine guide uses
        String known = guide.knownRegions();
        Message research = research(dish, preference, known);
        Set<String> sources = SourceLinks.cited(research);

        // without a single source there is nothing we can trust, so the second call is skipped
        if (sources.isEmpty()) {
            return new FoundPairing(new PairingAnswer(List.of()), sources);
        }
        String text = research.content().stream()
                .flatMap(block -> block.text().stream())
                .map(TextBlock::text)
                .collect(Collectors.joining());
        // sometimes the search ends without any text, then there is nothing to format
        if (text.isBlank()) {
            return new FoundPairing(new PairingAnswer(List.of()), sources);
        }
        return new FoundPairing(format(text, known, sources), sources);
    }

    // step 1, haiku searches the trusted sites and answers in plain text
    private Message research(String dish, WinePreference preference, String known) {
        String colour = switch (preference) {
            case WHITE -> "Only suggest white wines, three different ones.";
            case RED -> "Only suggest red wines, three different ones.";
            case SUGGESTED -> "Any colour is fine, pick what suits the dish best.";
        };
        MessageCreateParams params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(3000)
                .system(RESEARCH_PROMPT.formatted(colour, known))
                .addTool(WebSearchTool20250305.builder().maxUses(3).allowedDomains(SITES).build())
                .addUserMessage(dish)
                .build();
        return claude.messages().create(params);
    }

    // step 2, the same answer turned into the pairing form, no web search here
    private PairingAnswer format(String research, String known, Set<String> sources) {
        StructuredMessageCreateParams<PairingAnswer> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(2000)
                .system(FORMAT_PROMPT.formatted(known, String.join("\n", sources)))
                .outputConfig(PairingAnswer.class)
                .addUserMessage(research)
                .build();

        return claude.messages().create(params).content().stream()
                .flatMap(block -> block.text().stream())
                .map(textBlock -> textBlock.text())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("the sommelier gave no answer"));
    }

    private static List<String> sites() {
        List<String> sites = new ArrayList<>(BottleFinderService.TRUSTED_SITES);
        sites.add("winefolly.com");
        return List.copyOf(sites);
    }
}