package se.svent.tasting.wine;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/wine/pairing")
public class FoodPairingController {

    private final FoodPairingService pairings;

    public FoodPairingController(FoodPairingService pairings) {
        this.pairings = pairings;
    }

    // GET /api/wine/pairing/dishes
    // the eight dishes with their kinds, for the buttons on the page
    @GetMapping("/dishes")
    public List<PairingDish> dishes() {
        return pairings.dishes();
    }
}