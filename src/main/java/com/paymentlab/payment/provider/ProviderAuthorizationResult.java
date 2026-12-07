package com.paymentlab.payment.provider;

public record ProviderAuthorizationResult(boolean approved, String providerReference, String declineCode) {

    public static ProviderAuthorizationResult approved(String providerReference) {
        return new ProviderAuthorizationResult(true, providerReference, null);
    }

    public static ProviderAuthorizationResult declined(String declineCode) {
        return new ProviderAuthorizationResult(false, null, declineCode);
    }
}
