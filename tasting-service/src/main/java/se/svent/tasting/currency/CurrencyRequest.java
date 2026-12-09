package se.svent.tasting.currency;

import jakarta.validation.constraints.NotNull;

// the body for changing currency, like {"currency": "EUR"}
public record CurrencyRequest(@NotNull CurrencyCode currency) {
}