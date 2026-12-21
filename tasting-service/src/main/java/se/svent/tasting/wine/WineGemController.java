package se.svent.tasting.wine;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import se.svent.tasting.currency.CurrencyCode;
import se.svent.tasting.user.AppUser;
import se.svent.tasting.user.AppUserRepository;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/wine")
public class WineGemController {

    private final WineGemService gems;
    private final AppUserRepository users;

    public WineGemController(WineGemService gems, AppUserRepository users) {
        this.gems = gems;
        this.users = users;
    }

    // GET /api/wine/gems?colour=RED&country=Spain&grape=Garnacha&maxPrice=300
    // every filter is optional, maxPrice is in the currency the user picked
    @GetMapping("/gems")
    public GemsResponse gems(@RequestParam(required = false) WineColour colour,
                             @RequestParam(required = false) String country,
                             @RequestParam(required = false) String grape,
                             @RequestParam(required = false) BigDecimal maxPrice,
                             Authentication authentication) {
        if (maxPrice != null && maxPrice.signum() <= 0) {
            throw new IllegalArgumentException("maxPrice must be more than 0");
        }
        // a visitor without an account sees prices in swedish kronor
        CurrencyCode currency = authentication == null
                ? CurrencyCode.SEK
                : users.findByUsername(authentication.getName())
                .map(AppUser::getCurrency)
                .orElseThrow(() -> new IllegalStateException("logged in user not found"));
        return gems.find(colour, country, grape, maxPrice, currency);
    }
}