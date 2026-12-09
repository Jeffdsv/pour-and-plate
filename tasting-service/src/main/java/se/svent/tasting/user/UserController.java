package se.svent.tasting.user;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import se.svent.tasting.currency.CurrencyRequest;
import se.svent.tasting.restaurant.RestaurantResponse;
import se.svent.tasting.restaurant.RestaurantService;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AppUserRepository users;
    private final RestaurantService restaurants;

    public UserController(AppUserRepository users, RestaurantService restaurants) {
        this.users = users;
        this.restaurants = restaurants;
    }

    // GET /api/users gives everyone with an account plus their visited and want to go counts
    @GetMapping
    public List<UserSummary> findAll() {
        return users.summarizeUsers();
    }

    // GET /api/users/3/restaurants gives someone elses map, read only
    @GetMapping("/{id}/restaurants")
    public List<RestaurantResponse> restaurantsOf(@PathVariable Long id) {
        return restaurants.findAllForUser(id);
    }

    // PUT /api/users/me/currency changes which currency the logged in user sees prices in
    @PutMapping("/me/currency")
    public se.svent.tasting.user.UserResponse changeCurrency(@Valid @RequestBody CurrencyRequest body, Authentication authentication) {
        AppUser me = users.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("logged in user not found"));
        me.changeCurrency(body.currency());
        return se.svent.tasting.user.UserResponse.from(users.save(me));
    }
}