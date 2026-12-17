package se.svent.tasting.collection;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.WebSearchTool20250305;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import se.svent.tasting.wine.WebResearch;

import java.util.List;
import java.util.Set;

// searches trusted food sites for places that belong in a list, like best lunch in stockholm
@Service
public class CollectionFinderService {

    // swedish and global food guides the search may use
    // the ai only reads them and links to them, their texts are never stored
    static final List<String> TRUSTED_SITES = List.of(
            "whiteguide.com", "guide.michelin.com", "thatsup.se", "timeout.com",
            "dn.se", "svd.se", "gp.se", "sydsvenskan.se", "gourmet.se");

    private static final String RESEARCH_PROMPT = """
            You help a Swedish restaurant app make lists of good places.
            Search the web and find up to ten places that the articles you find recommend for the list.
            Prefer articles from 2025 or later, because restaurants open and close often.
            Older articles are fine only for classic places that have been open for more than ten years.
            Skip any place an article says has closed.
            For each place give the name, the address or area, one short sentence on why it belongs,
            and the date of the article.
            Keep the whole answer short, at most about 250 words.
            """;

    private static final String FORMAT_PROMPT = """
            Turn the answer below into the requested format.
            Keep the facts from the answer and do not add new places.
            Write every note in your own words, never copy sentences from the articles.
            Never mention scores, points or ratings from the articles.
            The sourceUrl of each place must be exactly one of the source links below,
            the one the place came from. Leave out a place that has no source link.

            Source links:
            %s
            """;

    // what the search found and every link the answer was built on
    public record FoundPlaces(CollectionAnswer answer, Set<String> sources) {
    }

    private final AnthropicClient claude;
    private final String model;

    public CollectionFinderService(AnthropicClient claude, @Value("${app.ai.model}") String model) {
        this.claude = claude;
        this.model = model;
    }

    // hint is what to look for, like best lunch restaurants in stockholm
    public FoundPlaces find(String hint) {
        WebResearch.Result research = research(hint);
        Set<String> sources = research.sources();

        // without a source or without text there is nothing we can trust, so the second call is skipped
        if (sources.isEmpty() || research.text().isBlank()) {
            return new FoundPlaces(new CollectionAnswer(List.of()), sources);
        }
        return new FoundPlaces(format(research.text(), sources), sources);
    }

    // step 1, haiku searches the trusted sites and answers in plain text
    private WebResearch.Result research(String hint) {
        MessageCreateParams params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(4000)
                .system(RESEARCH_PROMPT)
                .addTool(WebSearchTool20250305.builder().maxUses(4).allowedDomains(TRUSTED_SITES).build())
                .addUserMessage("Find places for this list: " + hint + ".")
                .build();
        return WebResearch.run(claude, params);
    }

    // step 2, the same answer turned into the place form, no web search here
    private CollectionAnswer format(String research, Set<String> sources) {
        StructuredMessageCreateParams<CollectionAnswer> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(3000)
                .system(FORMAT_PROMPT.formatted(String.join("\n", sources)))
                .outputConfig(CollectionAnswer.class)
                .addUserMessage(research)
                .build();

        return claude.messages().create(params).content().stream()
                .flatMap(block -> block.text().stream())
                .map(textBlock -> textBlock.text())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("the search gave no places"));
    }
}