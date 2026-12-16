package se.svent.tasting.wine;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.TextBlock;
import com.anthropic.models.messages.WebSearchTool20250305;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// finds three real bottles for a suggested wine, only from wine critics and only with a link to the review
@Service
public class BottleFinderService {

    // wine critics and magazines the search may use, global ones and swedish ones
    // the ai only reads them and links to them, their texts and scores are never stored
    static final List<String> TRUSTED_SITES = List.of(
            "decanter.com", "jancisrobinson.com", "timatkin.com", "wineanorak.com",
            "falstaff.com", "gamberorosso.it",
            "wineenthusiast.com", "winespectator.com", "vinous.com", "jamessuckling.com",
            "systembolaget.se", "alltomvin.se", "dinvinguide.se", "munskankarna.se");

    private static final String GEMS = """
            Look for hidden gems: small and family estates, lesser known regions and grapes,
            great value around 15 to 30 euros.""";

    private static final String CLASSICS = """
            Look for classics: well known, highly rated producers and famous wines
            that are still fair value, around 20 to 50 euros.""";

    private static final String SWEDEN = """
            The user lives in Sweden. Only suggest bottles that are sold at Systembolaget,
            and check systembolaget.se or the Swedish wine sites for them.""";

    private static final String WORLDWIDE = """
            The bottles may come from anywhere, but prefer ones that are easy to buy in Europe.""";

    private static final String RESEARCH_PROMPT = """
            You are a sommelier in a Swedish wine app for beginners.
            The user wants three real bottles of one wine to drink with a dish.
            %s
            %s
            Search the web for reviews and only suggest bottles that a review you found recommends.
            For each bottle give the producer, the wine name, the country and region, the price and
            its currency exactly as the source gives it, and one short sentence on why it is good with this dish.
            %s
            Keep the whole answer short, at most about 150 words.
            """;

    private static final String FORMAT_PROMPT = """
            Turn the sommelier answer below into the requested format.
            Keep the facts from the answer and do not add new bottles.
            Write every why in your own words, never copy sentences from the reviews.
            Never mention scores, points or ratings from the reviews.
            Only give a price when the source shows one, otherwise 0.
            Write every why in your own words, never copy sentences from the reviews.
            The sourceUrl of each bottle must be exactly one of the source links below,
            the one the bottle came from. Leave out a bottle that has no source link.
            Keep each price in the currency the answer gives, or 0 when the answer gives no price.

            Source links:
            %s
            """;

    // what the search found and every link the answer was built on
    public record FoundBottles(BottleAnswer answer, Set<String> sources) {
    }

    private final AnthropicClient claude;
    private final String model;

    public BottleFinderService(AnthropicClient claude, @Value("${app.ai.model}") String model) {
        this.claude = claude;
        this.model = model;
    }

    // hint is the producers we already have for this wine, empty when we have none
    public FoundBottles find(String style, String dish, BottleMode mode, BottleMarket market, String hint) {
        Message research = research(style, dish, mode, market, hint);
        Set<String> sources = sources(research);

        // without a single source there is nothing we can trust, so the second call is skipped
        if (sources.isEmpty()) {
            return new FoundBottles(new BottleAnswer(List.of()), sources);
        }
        String text = research.content().stream()
                .flatMap(block -> block.text().stream())
                .map(TextBlock::text)
                .collect(Collectors.joining());
        return new FoundBottles(format(text, sources), sources);
    }

    // step 1, haiku searches the trusted sites and answers in plain text
    private Message research(String style, String dish, BottleMode mode, BottleMarket market, String hint) {
        String liked = hint.isBlank() ? "" : "Producers we already like for this wine: " + hint + ".";
        String system = RESEARCH_PROMPT.formatted(
                mode == BottleMode.GEMS ? GEMS : CLASSICS,
                market == BottleMarket.SE ? SWEDEN : WORLDWIDE,
                liked);

        MessageCreateParams params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(3000)
                .system(system)
                .addTool(WebSearchTool20250305.builder().maxUses(3).allowedDomains(TRUSTED_SITES).build())
                .addUserMessage("Three good bottles of " + style + " to drink with " + dish + ".")
                .build();
        return claude.messages().create(params);
    }

    // every link the answer cites, in the order they appear
    private Set<String> sources(Message message) {
        Set<String> urls = new LinkedHashSet<>();
        message.content().stream()
                .flatMap(block -> block.text().stream())
                .flatMap(text -> text.citations().stream().flatMap(List::stream))
                .flatMap(citation -> citation.webSearchResultLocation().stream())
                .forEach(location -> urls.add(location.url()));
        return urls;
    }

    // step 2, the same answer turned into the bottle form, no web search here
    private BottleAnswer format(String research, Set<String> sources) {
        StructuredMessageCreateParams<BottleAnswer> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(2000)
                .system(FORMAT_PROMPT.formatted(String.join("\n", sources)))
                .outputConfig(BottleAnswer.class)
                .addUserMessage(research)
                .build();

        return claude.messages().create(params).content().stream()
                .flatMap(block -> block.text().stream())
                .map(textBlock -> textBlock.text())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("the sommelier gave no bottles"));
    }
}