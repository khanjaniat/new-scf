package caspco.ir.scf.security;

/**
 * Normalized claims extracted from a validated Keycloak JWT.
 *
 * @param username     from {@code preferred_username} (required)
 * @param role         from {@code lotusRoles} (required)
 * @param userId       optional; usually absent for pure SSO staff
 * @param companyId    optional in JWT; enriched at authentication for ADMIN/BRANCH
 * @param branchCode   required for BRANCH role; maps to {@code PROVIDER_BRANCH.BRANCH_CODE}
 * @param displayName  from JWT {@code name} claim (full name; distinct from {@code preferred_username})
 * @param branchName   from JWT {@code branchName} claim
 * @param position     from JWT {@code position} claim
 */
public record KeycloakTokenClaims(
        String username,
        String role,
        Long userId,
        Long companyId,
        String branchCode,
        String displayName,
        String branchName,
        String position
) {
}
