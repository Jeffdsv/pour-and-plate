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
            Prefer regions from the known list below. Search the web only when the list has no good match,
            or to check producers and prices.
            Good tips are entry wines from top rated estates, hidden regions, old vines and forgotten grapes,
            usually under 30 euros a bottle.
            Suggest one to three regions, each with one to three producers and the usual price of their
            entry bottle in euros when you know it.

            Known regions:
            %s
            """;

    private static final String FORMAT_PROMPT = """
            Turn the wine guide answer below into the requested format.
            Keep the facts from the answer and do not add new regions or producers.
            Write prices in euros, or 0 when the answer gives no price.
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
        String research = research(question, history);
        return format(research);
    }

    // step 1, haiku answers in plain text and may search the web
    private String research(String question, List<GuideTurn> history) {
        MessageCreateParams.Builder params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(1500)
                .system(RESEARCH_PROMPT.formatted(knownRegions()))
                .addTool(WebSearchTool20250305.builder().maxUses(2).build());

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
    private GuideAnswer format(String research) {
        StructuredMessageCreateParams<GuideAnswer> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(2000)
                .system(FORMAT_PROMPT)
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
    private String knownRegions() {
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