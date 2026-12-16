package se.svent.tasting.wine;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.TextBlock;
import com.anthropic.models.messages.WebSearchTool20250305;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

// asks haiku which wines go with a dish, in the same two steps as the wine guide
@Service
public class PairingGuideService {

    private static final String RESEARCH_PROMPT = """
            You are a friendly sommelier in a Swedish wine app for beginners.
            The user tells you a dish. Suggest exactly three wines for it: the best match first,
            then one that also works, then one that could work.
            For each wine give the style or grape, the colour, one short sentence on why it works
            with this dish, and one wine region to buy it from.
            Use a region from the known list below when one fits well. When none fits, use web search
            to find a real region and one or two producers with the usual price of their entry bottle in euros.
            Aim for bottles around 15 to 30 euros. Prefer small and family estates over big brands.
            If the message is not a dish or food, say so briefly and suggest no wines.
            Keep the whole answer short, at most about 150 words.

            Known regions:
            %s
            """;

    private static final String FORMAT_PROMPT = """
            Turn the sommelier answer below into the requested format.
            Keep the facts from the answer and do not add new wines, regions or producers.
            Keep the order, best match first.
            Write the region name alone, like Morgon, without the wider area in brackets.
            If the region is in the known list, use exactly the name from the list.
            Write prices in euros, or 0 when the answer gives no price.

            Known regions:
            %s
            """;

    private final AnthropicClient claude;
    private final WineGuideService guide;
    private final String model;

    public PairingGuideService(AnthropicClient claude, WineGuideService guide, @Value("${app.ai.model}") String model) {
        this.claude = claude;
        this.guide = guide;
        this.model = model;
    }

    // three wines for one dish
    public PairingAnswer ask(String dish) {
        // the same list of our regions as the wine guide uses
        String known = guide.knownRegions();
        String research = research(dish, known);
        return format(research, known);
    }

    // step 1, haiku answers in plain text and may search the web
    private String research(String dish, String known) {
        MessageCreateParams params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(3000)
                .system(RESEARCH_PROMPT.formatted(known))
                .addTool(WebSearchTool20250305.builder().maxUses(2).build())
                .addUserMessage(dish)
                .build();

        Message answer = claude.messages().create(params);

        // with web search the answer comes in several text pieces, glue them together
        return answer.content().stream()
                .flatMap(block -> block.text().stream())
                .map(TextBlock::text)
                .collect(Collectors.joining());
    }

    // step 2, the same answer turned into the pairing form, no web search here
    private PairingAnswer format(String research, String known) {
        StructuredMessageCreateParams<PairingAnswer> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(2000)
                .system(FORMAT_PROMPT.formatted(known))
                .outputConfig(PairingAnswer.class)
                .addUserMessage(research)
                .build();

        return claude.messages().create(params).content().stream()
                .flatMap(block -> block.text().stream())
                .map(textBlock -> textBlock.text())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("the sommelier gave no answer"));
    }
}