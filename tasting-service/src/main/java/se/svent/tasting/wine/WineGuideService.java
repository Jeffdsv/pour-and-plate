package se.svent.tasting.wine;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.TextBlock;
import com.anthropic.models.messages.WebSearchTool20250305;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

// asks haiku for wine tips in two steps, first research with web search, then fill in the label form
@Service
public class WineGuideService {

    // how many earlier messages are sent along, enough for follow up questions
    private static final int RECENT_TURNS = 6;

    private static final String RESEARCH_PROMPT = """
            You are a friendly wine guide in a Swedish wine app for beginners.
            Help the user find good wine they can actually buy, and explain it simply without wine jargon.
            Always suggest exactly three different regions.
            At most one of them may come from the known list below. Use web search to find the others,
            real gems that the list does not have yet.
            Good tips are entry wines from top rated estates, hidden regions, old vines and forgotten grapes.
            Aim for bottles around 15 to 30 euros. Only suggest more expensive wines when the user
            asks for something special or gives a higher budget.
            Prefer small and family estates and respected quality growers, not big mass market brands.
            Give each region one to three producers and the usual price of their entry bottle in euros
            when you know it.
            Keep the whole answer short, at most about 150 words.

            Known regions:
            %s
            """;

    private static final String FORMAT_PROMPT = """
            Turn the wine guide answer below into the requested format.
            Keep the facts from the answer and do not add new regions or producers.
            Write the region name alone, like Morgon, without the wider area in brackets.
            If the region is in the known list, use exactly the name from the list.
            Write prices in euros, or 0 when the answer gives no price.
            The reply talks directly to the user about the wines.
            Never mention the answer, the format, or that something was cut off.

            Known regions:
            %s
            """;

    private final AnthropicClient claude;
    private final JdbcTemplate jdbc;
    private final String model;

    public WineGuideService(AnthropicClient claude, JdbcTemplate jdbc, @Value("${app.ai.model}") String model) {
        this.claude = claude;
        this.jdbc = jdbc;
        this.model = model;
    }

    // the whole guide answer for one question
    public GuideAnswer ask(String question, List<GuideTurn> history) {
        // read once and used in both steps
        String known = knownRegions();
        String research = research(question, history, known);
        // sometimes the search ends without any text, then there is nothing to turn into labels
        if (research.isBlank()) {
            return new GuideAnswer("I could not find a good answer this time. Try asking in another way.", List.of());
        }
        return format(research, known);
    }

    // step 1, haiku answers in plain text and may search the web
    private String research(String question, List<GuideTurn> history, String known) {
        MessageCreateParams.Builder params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(3000)
                .system(RESEARCH_PROMPT.formatted(known))
                .addTool(WebSearchTool20250305.builder().maxUses(3).build());

        // the last messages of the conversation, so follow up questions make sense
        for (GuideTurn turn : recent(history)) {
            if (turn.fromUser()) {
                params.addUserMessage(turn.text());
            } else {
                params.addAssistantMessage(turn.text());
            }
        }
        params.addUserMessage(question);

        Message answer = claude.messages().create(params.build());

        // with web search the answer comes in several text pieces, glue them together
        return answer.content().stream()
                .flatMap(block -> block.text().stream())
                .map(TextBlock::text)
                .collect(Collectors.joining());
    }

    // step 2, the same answer turned into the label form, no web search here
    private GuideAnswer format(String research, String known) {
        StructuredMessageCreateParams<GuideAnswer> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(2000)
                .system(FORMAT_PROMPT.formatted(known))
                .outputConfig(GuideAnswer.class)
                .addUserMessage(research)
                .build();

        return claude.messages().create(params).content().stream()
                .flatMap(block -> block.text().stream())
                .map(textBlock -> textBlock.text())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("the guide gave no answer"));
    }

    // our regions as short lines like Spain: Sierra de Gredos (Garnacha)
     String knownRegions() {
        List<String> lines = jdbc.queryForList("""
                SELECT country || ': ' || name || ' (' || grapes || ')'
                FROM wine_region
                ORDER BY country, name
                """, String.class);
        return String.join("\n", lines);
    }

    // the last few messages, and never starting with the guide since the api wants the user first
    private List<GuideTurn> recent(List<GuideTurn> history) {
        if (history == null || history.isEmpty()) {
            return List.of();
        }
        List<GuideTurn> last = history.subList(Math.max(0, history.size() - RECENT_TURNS), history.size());
        int start = 0;
        while (start < last.size() && !last.get(start).fromUser()) {
            start++;
        }
        return last.subList(start, last.size());
    }
}