package se.svent.tasting.wine;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.WebSearchTool20250305;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

// asks haiku for wine tips in two steps, first research with web search, then fill in the label form
@Service
public class WineGuideService {

    // how many earlier messages are sent along, enough for follow up questions
    private static final int RECENT_TURNS = 6;

    private static final String RESEARCH_PROMPT = """
            You are a friendly wine guide in a Swedish wine app for beginners.
            Help the user find good wine they can actually buy, and explain it simply without wine jargon.
            Always suggest exactly three different regions, never fewer, each with at least one producer.
            Even when the user asks for something narrow, find three different regions that fit.
            %s
            %s
            Only suggest more expensive wines when the user asks for something special or gives a higher budget.
            Give each region one to three producers and the usual price of their entry bottle in euros
            when you know it. Base your tips on what the wine critics you find recommend.
            Never mention scores or points from the reviews.
            Keep the whole answer short, at most about 150 words.

            Known regions:
            %s
            """;

    // hidden gems: new finds from small growers, our own list is used at most once
    private static final String GEMS = """
            The user wants hidden gems. At most one region may come from the known list below.
            Use web search to find the others, real gems that the list does not have yet.
            Good tips are entry wines from top rated estates, hidden regions, old vines and forgotten grapes.
            Prefer small and family estates and respected quality growers, not big mass market brands.
            Aim for bottles around 15 to 30 euros.""";

    // classics: the famous names, still at a fair price
    private static final String CLASSICS = """
            The user wants classics: famous, highly rated regions and benchmark producers that are
            still fair value. Regions from the known list are welcome. Avoid overpriced trophy wines
            and big mass market brands. Aim for bottles around 20 to 50 euros.""";

    private static final String SWEDEN = """
            The user lives in Sweden. Pick producers whose wines are sold at Systembolaget
            and check systembolaget.se or the Swedish wine sites for them.
            If one region has few bottles there, choose another region rather than giving fewer than three.""";

    private static final String WORLDWIDE = """
            The producers can be from anywhere, but prefer wines that are easy to buy in Europe.""";

    // wine critics, magazines and shops the search may use, so tips come from people who know wine
    private static final List<String> SITES = sites();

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

    // the whole guide answer for one question, with the hidden gems or classics and sweden or anywhere choice
    public GuideAnswer ask(String question, List<GuideTurn> history, BottleMode mode, BottleMarket market) {
        // read once and used in both steps
        String known = knownRegions();
        String research = research(question, history, mode, market, known);
        // sometimes the search ends without any text, then there is nothing to turn into labels
        if (research.isBlank()) {
            return new GuideAnswer("I could not find a good answer this time. Try asking in another way.", List.of());
        }
        return format(research, known);
    }

    // step 1, haiku answers in plain text and may search the web
    private String research(String question, List<GuideTurn> history, BottleMode mode, BottleMarket market,
                            String known) {
        String system = RESEARCH_PROMPT.formatted(
                mode == BottleMode.CLASSICS ? CLASSICS : GEMS,
                market == BottleMarket.SE ? SWEDEN : WORLDWIDE,
                known);
        MessageCreateParams.Builder params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(3000)
                .system(system)
                .addTool(WebSearchTool20250305.builder().maxUses(3).allowedDomains(SITES).build());

        // the last messages of the conversation, so follow up questions make sense
        for (GuideTurn turn : recent(history)) {
            if (turn.fromUser()) {
                params.addUserMessage(turn.text());
            } else {
                params.addAssistantMessage(turn.text());
            }
        }
        params.addUserMessage(question);

        // a paused search is continued, the text pieces come back glued together
        return WebResearch.run(claude, params.build()).text();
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

    private static List<String> sites() {
        List<String> sites = new java.util.ArrayList<>(BottleFinderService.TRUSTED_SITES);
        sites.add("winefolly.com");
        return List.copyOf(sites);
    }
}