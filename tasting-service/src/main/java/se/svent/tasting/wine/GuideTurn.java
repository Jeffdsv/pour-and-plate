package se.svent.tasting.wine;

// one message in the guide conversation, role is user or guide
public record GuideTurn(String role, String text) {

    public boolean fromUser() {
        return "user".equalsIgnoreCase(role);
    }
}