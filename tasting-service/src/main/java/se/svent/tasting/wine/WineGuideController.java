package se.svent.tasting.wine;

import com.anthropic.errors.AnthropicException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import se.svent.tasting.ai.GuideLimitService;
import se.svent.tasting.currency.CurrencyCode;
import se.svent.tasting.user.AppUser;
import se.svent.tasting.user.AppUserRepository;
import se.svent.tasting.wine.GemsResponse.GemRegion;

import java.util.List;

@RestController
@RequestMapping("/api/wine")
public class WineGuideController {

    private static final Logger log = LoggerFactory.getLogger(WineGuideController.class);

    // what the frontend sends, the question and the last messages of the conversation
    // mode and market are the hidden gems or classics and sweden or anywhere choice, empty means gems anywhere
    public record GuideRequest(@NotBlank @Size(max = 500) String message,
                               @Size(max = 20) List<@Valid GuideTurn> history,
                               BottleMode mode, BottleMarket market) {
    }

    // the guide reply and its labels, in the same format as the gems page
    public record GuideResponse(String reply, CurrencyCode currency, List<GemRegion> gems) {
    }

    private final WineGuideService guide;
    private final GuideLabelCleaner cleaner;
    private final WineGuideStore store;
    private final WineGemService gems;
    private final GuideLimitService limits;
    private final AppUserRepository users;
    private final String apiKey;

    public WineGuideController(WineGuideService guide, GuideLabelCleaner cleaner, WineGuideStore store,
                               WineGemService gems, GuideLimitService limits, AppUserRepository users,
                               @Value("${app.ai.api-key}") String apiKey) {
        this.guide = guide;
        this.cleaner = cleaner;
        this.store = store;
        this.gems = gems;
        this.limits = limits;
        this.users = users;
        this.apiKey = apiKey;
    }

    // POST /api/wine/guide asks the ai guide, saves what it finds and gives back labels
    @PostMapping("/guide")
    public GuideResponse ask(@Valid @RequestBody GuideRequest body, Authentication authentication) {
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "the AI guide is not set up");
        }

        AppUser me = users.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("logged in user not found"));

        if (!limits.tryUse(me.getId())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "you have used all of today's questions, try again tomorrow");
        }

        GuideAnswer answer;
        try {
            BottleMode mode = body.mode() == null ? BottleMode.GEMS : body.mode();
            BottleMarket market = body.market() == null ? BottleMarket.ANY : body.market();
            answer = guide.ask(body.message(), body.history(), mode, market);
        } catch (AnthropicException e) {
            // the real reason goes to the log, the user gets a short message
            log.warn("AI guide failed: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "the AI guide is not available right now");
        }

        List<String> names = store.save(cleaner.clean(answer.labels()));
        return new GuideResponse(answer.reply(), me.getCurrency(), gems.byNames(names, me.getCurrency()));
    }
}