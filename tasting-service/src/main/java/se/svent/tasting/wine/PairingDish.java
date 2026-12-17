package se.svent.tasting.wine;

import java.util.List;

// one dish on the pairing page with its kinds, like meat with beef and pork
public record PairingDish(Long id, String name, List<Kind> kinds) {

    // a kind the user can click, the hint is the small text under it
    public record Kind(Long id, String name, String hint) {
    }
}