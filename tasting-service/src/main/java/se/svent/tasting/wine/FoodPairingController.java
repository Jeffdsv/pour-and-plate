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
import se.svent.tasting.user.Role;
import se.svent.tasting.wine.BottleFinderService.FoundBottles;
import se.svent.tasting.wine.PairingGuideService.FoundPairing;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/wine/pairing")
public class FoodPairingController {

    private static final Logger log = LoggerFactory.getLogger(FoodPairingController.class);

    // what the frontend sends when the user types a dish, it fits the name column in food_kind
    public record AskRequest(@NotBlank @Size(max = 60) String dish) {
    }

    // what the frontend sends when the user wants three whites or three reds instead of our suggestion
    // search is only true when the user pressed the button that uses one of the daily questions
    public record ColourRequest(@NotNull Long kind, @NotNull WinePreference preference, boolean search) {
    }

    // what the frontend sends for a clicked bottle: which kind, which of its three wines, the two choices
    // and search, which is only true when the user pressed the button that uses one of the daily questions
    // preference says which three wines the rank belongs to, our suggestion when it is left out
    public record BottlesRequest(@NotNull Long kind, WinePreference preference, @Min(1) @Max(3) int rank,
                                 @NotNull BottleMode mode, @NotNull BottleMarket market, boolean search) {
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

    // GET /api/wine/pairing?kind=3 and optional preference=WHITE or RED, our own suggestion when left out
    // the three wines for one kind, producer prices in the currency the user picked
    @GetMapping
    public PairingWines wines(@RequestParam long kind,
                              @RequestParam(defaultValue = "SUGGESTED") WinePreference preference,
                              Authentication authentication) {
        return pairings.wines(kind, preference, currency(authentication));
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
        FoundPairing found;
        try {
            found = sommelier.ask(dish, WinePreference.SUGGESTED);
        } catch (AnthropicException e) {
            throw aiDown(e);
        }
        return pairings.saveAsked(dish, found, currency);
    }

    // POST /api/wine/pairing/colour with a kind and WHITE or RED
    // saved wines of that colour always come back for free, the ai only searches when search is true
    @PostMapping("/colour")
    public PairingWines colour(@Valid @RequestBody ColourRequest body, Authentication authentication) {
        if (body.preference() == WinePreference.SUGGESTED) {
            throw new IllegalArgumentException("choose WHITE or RED");
        }
        CurrencyCode currency = currency(authentication);

        PairingWines saved = pairings.wines(body.kind(), body.preference(), currency);
        if (!saved.wines().isEmpty() || !body.search()) {
            return saved;
        }

        // a new search costs money, so only a logged in user may start one
        useOneQuestion(me(authentication));
        // a curated kind is asked like Turkey (Poultry), a typed dish just by its name
        String dish = saved.dish() == null ? saved.kind() : saved.kind() + " (" + saved.dish() + ")";
        FoundPairing found;
        try {
            found = sommelier.ask(dish, body.preference());
        } catch (AnthropicException e) {
            throw aiDown(e);
        }
        return pairings.savePreference(body.kind(), body.preference(), found, currency);
    }

    // POST /api/wine/pairing/bottles with the clicked wine and the two choices
    // saved bottles always come back for free, the ai only searches when search is true
    @PostMapping("/bottles")
    public PairingBottles bottles(@Valid @RequestBody BottlesRequest body, Authentication authentication) {
        CurrencyCode currency = currency(authentication);
        WinePreference preference = body.preference() == null ? WinePreference.SUGGESTED : body.preference();
        PairingBottleService.Wine wine = bottles.wine(body.kind(), preference, body.rank());

        Optional<PairingBottles> saved = bottles.saved(wine.pairingId(), body.mode(), body.market(), currency);
        if (saved.isPresent()) {
            return saved.get();
        }
        // nothing saved and no search asked for, so the page shows the search button
        if (!body.search()) {
            return new PairingBottles(body.mode(), body.market(), currency, false, List.of());
        }

        // a new search costs money, so only a logged in user may start one
        useOneQuestion(me(authentication));
        FoundBottles found;
        try {
            found = finder.find(wine.style(), wine.dish(), body.mode(), body.market(), wine.hint());
        } catch (AnthropicException e) {
            throw aiDown(e);
        }
        return bottles.save(wine, body.mode(), body.market(), found, currency);
    }

    // the ai must be set up and the user must have questions left today, the same limit as the wine guide
    // the admin has no limit
    private void useOneQuestion(AppUser me) {
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "the AI sommelier is not set up");
        }
        if (me.getRole() != Role.ADMIN && !limits.tryUse(me.getId())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "you have used all of today's questions, try again tomorrow");
        }
    }

    // the real reason goes to the log, the user gets a short message
    private ResponseStatusException aiDown(AnthropicException e) {
        log.warn("AI sommelier failed: {}", e.getMessage());
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "the AI sommelier is not available right now");
    }

    // a visitor without an account sees prices in swedish kronor
    private CurrencyCode currency(Authentication authentication) {
        return authentication == null ? CurrencyCode.SEK : me(authentication).getCurrency();
    }

    // the logged in user, a visitor without an account gets 401 and the page asks them to log in
    private AppUser me(Authentication authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "log in to ask the AI sommelier");
        }
        return users.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("logged in user not found"));
    }
}