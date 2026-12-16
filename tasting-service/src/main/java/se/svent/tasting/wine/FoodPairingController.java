package se.svent.tasting.wine;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import se.svent.tasting.currency.CurrencyCode;
import se.svent.tasting.user.AppUser;
import se.svent.tasting.user.AppUserRepository;

import java.util.List;

@RestController
@RequestMapping("/api/wine/pairing")
public class FoodPairingController {

    private final FoodPairingService pairings;
    private final AppUserRepository users;

    public FoodPairingController(FoodPairingService pairings, AppUserRepository users) {
        this.pairings = pairings;
        this.users = users;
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
        CurrencyCode currency = users.findByUsername(authentication.getName())
                .map(AppUser::getCurrency)
                .orElseThrow(() -> new IllegalStateException("logged in user not found"));
        return pairings.wines(kind, currency);
    }
}