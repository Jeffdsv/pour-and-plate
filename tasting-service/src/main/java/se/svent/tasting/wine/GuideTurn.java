package se.svent.tasting.wine;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// one message in the guide conversation, role is user or guide
// the text is capped so nobody can send huge texts through the history
public record GuideTurn(
        @NotBlank @Pattern(regexp = "user|guide") String role,
        @NotBlank @Size(max = 2000) String text) {

    public boolean fromUser() {
        return "user".equals(role);
    }
}