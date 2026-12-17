package se.svent.tasting.wine;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.TextBlock;

import java.util.LinkedHashSet;
import java.util.Set;

// runs a question with web search and keeps going when claude pauses a long search
public final class WebResearch {

    // how many times a paused search may continue before we stop waiting
    private static final int MAX_CONTINUES = 3;

    // the whole answer as plain text and every link it cites
    public record Result(String text, Set<String> sources) {
    }

    private WebResearch() {
    }

    public static Result run(AnthropicClient claude, MessageCreateParams params) {
        StringBuilder text = new StringBuilder();
        Set<String> sources = new LinkedHashSet<>();
        MessageCreateParams current = params;

        for (int round = 0; round <= MAX_CONTINUES; round++) {
            Message answer = claude.messages().create(current);

            // with web search the answer comes in several text pieces, glue them together
            answer.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(TextBlock::text)
                    .forEach(text::append);
            sources.addAll(SourceLinks.cited(answer));

            boolean paused = answer.stopReason().map(StopReason.PAUSE_TURN::equals).orElse(false);
            if (!paused) {
                break;
            }
            // claude paused a long search, sending its answer back lets it carry on where it stopped
            current = current.toBuilder().addMessage(answer.toParam()).build();
        }
        return new Result(text.toString(), sources);
    }
}