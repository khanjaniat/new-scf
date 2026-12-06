package caspco.ir.scf.service;

import caspco.ir.scf.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtProperties jwtProperties;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtProperties.getKey().getBytes(StandardCharsets.UTF_8));
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private Boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    public String generateAccessToken(String username, Long userId, Long companyId, String role, Long barnchId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("companyId", companyId);
        if (role != null) {
            claims.put("role", role);
        }
        if (barnchId != null) {
            claims.put("barnchId", barnchId);
        }
        return createToken(claims, username, jwtProperties.getTokenTime());
    }

    public String generateRefreshToken(String username) {
        Map<String, Object> claims = new HashMap<>();
        return createToken(claims, username, jwtProperties.getRefreshTokenTime());
    }

    private String createToken(Map<String, Object> claims, String subject, long expiration) {
        return Jwts.builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }


    public Boolean validateToken(String token, String username) {
        try {
            final String extractedUsername = extractUsername(token);
            return (extractedUsername.equals(username) && !isTokenExpired(token));
        } catch (Exception e) {
            // Token is invalid (tampered, expired, or malformed)
            return false;
        }
    }


    public Boolean isTokenValid(String token) {
        try {
            // This will throw an exception if:
            // 1. Token signature is invalid (tampered with)
            // 2. Token is malformed
            // 3. Token secret key doesn't match
            Claims claims = extractAllClaims(token);

            // Check if token is expired
            if (isTokenExpired(token)) {
                return false;
            }

            // Check if required claims exist
            if (claims.getSubject() == null || claims.getSubject().isEmpty()) {
                return false;
            }

            return true;
        } catch (Exception e) {
            // Token is invalid - signature mismatch, tampered, or malformed
            return false;
        }
    }

    public Long extractUserId(String token) {
        Claims claims = extractAllClaims(token);
        Object userId = claims.get("userId");
        if (userId instanceof Integer) {
            return ((Integer) userId).longValue();
        } else if (userId instanceof Long) {
            return (Long) userId;
        }
        return null;
    }

    public String extractRole(String token) {
        Claims claims = extractAllClaims(token);
        Object role = claims.get("role");
        if (role == null) {
            return null;
        }
        // JSON numeric claims may deserialize as Integer/Long/Double; "3.0".toString() would break role mapping
        if (role instanceof Number n) {
            return String.valueOf(n.intValue());
        }
        return role.toString();
    }

    public Long extractCompanyId(String token) {
        Claims claims = extractAllClaims(token);
        Object companyId = claims.get("companyId");
        if (companyId instanceof Integer) {
            return ((Integer) companyId).longValue();
        } else if (companyId instanceof Long) {
            return (Long) companyId;
        }
        return null;
    }

    public Long extractBranchId(String token) {
        Claims claims = extractAllClaims(token);
        Object barnchId = claims.get("barnchId");
        if (barnchId instanceof Integer) {
            return ((Integer) barnchId).longValue();
        } else if (barnchId instanceof Long) {
            return (Long) barnchId;
        }
        return null;
    }
}

