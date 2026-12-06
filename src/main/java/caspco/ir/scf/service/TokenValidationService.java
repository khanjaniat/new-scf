package caspco.ir.scf.service;

import caspco.ir.scf.exception.AuthenticationException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.model.User;
import caspco.ir.scf.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;


@Service
@RequiredArgsConstructor
@Slf4j
public class TokenValidationService {

    private final JwtService jwtService;
    private final UserRepository userRepository;


    public boolean validateTokenCompletely(String token) {
        try {
            // 1. Check token signature and structure (prevents tampering)
            if (!jwtService.isTokenValid(token)) {
                log.warn("Token validation failed: Invalid signature or structure");
                return false;
            }

            // 2. Extract user information from token
            String username = jwtService.extractUsername(token);
            Long userId = jwtService.extractUserId(token);

            if (username == null || userId == null) {
                log.warn("Token validation failed: Missing username or userId in token");
                return false;
            }

            // 3. Verify user exists in database
            User user = userRepository.findByUsername(username)
                    .orElse(null);

            if (user == null) {
                log.warn("Token validation failed: User not found in database - username: {}", username);
                return false;
            }

            // 4. Verify userId from token matches database
            if (!user.getUserId().equals(BigDecimal.valueOf(userId))) {
                log.warn("Token validation failed: userId mismatch - token: {}, db: {}", 
                        userId, user.getUserId());
                return false;
            }

            // 5. Check if user is active
            if (user.getIsActive() == null || !user.getIsActive().equals(BigDecimal.ONE)) {
                log.warn("Token validation failed: User is inactive - username: {}", username);
                return false;
            }

            // 6. Check if user is locked
            if (user.getIsLocked() != null && user.getIsLocked().equals(BigDecimal.ONE)) {
                log.warn("Token validation failed: User account is locked - username: {}", username);
                return false;
            }

            log.debug("Token validation successful for user: {}", username);
            return true;

        } catch (Exception e) {
            log.error("Token validation error: {}", e.getMessage(), e);
            return false;
        }
    }


    public void validateTokenOrThrow(String token) {
        if (!validateTokenCompletely(token)) {
            throw new AuthenticationException(ErrorCode.INVALID_CREDENTIALS);
        }
    }
}

