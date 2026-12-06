package caspco.ir.scf.security;

public sealed interface KeycloakValidationResult permits KeycloakValidationResult.Success, KeycloakValidationResult.Failure {

    record Success(KeycloakTokenClaims claims) implements KeycloakValidationResult {
    }

    record Failure(FailureReason reason) implements KeycloakValidationResult {
    }

    enum FailureReason {
        INVALID_TOKEN,
        UNKNOWN_ROLE
    }

    static KeycloakValidationResult success(KeycloakTokenClaims claims) {
        return new Success(claims);
    }

    static KeycloakValidationResult failure(FailureReason reason) {
        return new Failure(reason);
    }
}
