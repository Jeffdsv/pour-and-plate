package se.svent.tasting.wine;

import com.anthropic.errors.AnthropicException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import se.svent.tasting.ai.GuideLimitService;
import se.svent.tasting.currency.CurrencyCode;
import se.svent.tasting.user.AppUser;
import se.svent.tasting.user.AppUserRepository;
import se.svent.tasting.wine.BottleFinderService.FoundBottles;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/wine/pairing")
public class FoodPairingController {

    private static final Logger log = LoggerFactory.getLogger(FoodPairingController.class);

    // what the frontend sends when the user types a dish, it fits the name column in food_kind
    public record AskRequest(@NotBlank @Size(max = 60) String dish) {
    }

    // what the frontend sends when a bottle is clicked: which kind, which of its three wines, and the two switches
    public record BottlesRequest(@NotNull Long kind, @Min(1) @Max(3) int rank,
                                 @NotNull BottleMode mode, @NotNull BottleMarket market) {
    }

    private final FoodPairingService pairings;
    private final PairingGuideService sommelier;
    private final PairingBottleService bottles;
    private final BottleFinderService finder;
    private final GuideLimitService limits;
    private final AppUserRepository users;
    private final String apiKey;

    public FoodPairingController(FoodPairingService pairings, PairingGuideService sommelier,
                                 PairingBottleService bottles, BottleFinderService finder,
                                 GuideLimitService limits, AppUserRepository users,
                                 @Value("${app.ai.api-key}") String apiKey) {
        this.pairings = pairings;
        this.sommelier = sommelier;
        this.bottles = bottles;
        this.finder = finder;
        this.limits = limits;
        this.users = users;
        this.apiKey = apiKey;
    }

    // GET /api/wine/pairing/dishes
    // the eight dishes with their kinds, for the buttons on the page
    @GetMapping("/dishes")
    public List<PairingDish> dishes() {
        return pairings.dishes();
    }

    // GET /api/wine/pairing?kind=3
    // the three wines for one kind, producer prices in the currency the user picked
    @GetMapping
    public PairingWines wines(@RequestParam long kind, Authentication authentication) {
        return pairings.wines(kind, me(authentication).getCurrency());
    }

    // POST /api/wine/pairing/ask with a dish the user typed
    // a dish asked before comes from the database, a new one is asked to the ai and saved
    @PostMapping("/ask")
    public PairingWines ask(@Valid @RequestBody AskRequest body, Authentication authentication) {
        AppUser me = me(authentication);
        CurrencyCode currency = me.getCurrency();

        // extra spaces are removed so the same dish is found again
        String dish = body.dish().strip().replaceAll("\\s+", " ");

        Optional<PairingWines> saved = pairings.asked(dish, currency);
        if (saved.isPresent()) {
            return saved.get();
        }

        useOneQuestion(me);
        PairingAnswer answer;
        try {
            answer = sommelier.ask(dish);
        } catch (AnthropicException e) {
            throw aiDown(e);
        }
        return pairings.saveAsked(dish, answer, currency);
    }

    // POST /api/wine/pairing/bottles with the clicked wine and the two switches
    // bottles found before come from the database, otherwise the ai searches trusted wine sites
    @PostMapping("/bottles")
    public PairingBottles bottles(@Valid @RequestBody BottlesRequest body, Authentication authentication) {
        AppUser me = me(authentication);
        PairingBottleService.Wine wine = bottles.wine(body.kind(), body.rank());

        Optional<PairingBottles> saved = bottles.saved(wine.pairingId(), body.mode(), body.market(), me.getCurrency());
        if (saved.isPresent()) {
            return saved.get();
        }

        useOneQuestion(me);
        FoundBottles found;
        try {
            found = finder.find(wine.style(), wine.dish(), body.mode(), body.market(), wine.hint());
        } catch (AnthropicException e) {
            throw aiDown(e);
        }
        return bottles.save(wine, body.mode(), body.market(), found, me.getCurrency());
    }

    // the ai must be set up and the user must have questions left today, the same limit as the wine guide
    private void useOneQuestion(AppUser me) {
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "the AI sommelier is not set up");
        }
        if (!limits.tryUse(me.getId())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "you have used all of today's questions, try again tomorrow");
        }
    }

    // the real reason goes to the log, the user gets a short message
    private ResponseStatusException aiDown(AnthropicException e) {
        log.warn("AI sommelier failed: {}", e.getMessage());
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "the AI sommelier is not available right now");
    }

    private AppUser me(Authentication authentication) {
        return users.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("logged in user not found"));
    }
}