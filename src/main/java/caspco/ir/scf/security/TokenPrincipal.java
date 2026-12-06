package caspco.ir.scf.security;

public record TokenPrincipal(
        TokenType source,
        String username,
        String role,
        Long userId,
        Long companyId,
        Long branchId,
        String branchCode,
        String displayName,
        String branchName,
        String position
) {
}
