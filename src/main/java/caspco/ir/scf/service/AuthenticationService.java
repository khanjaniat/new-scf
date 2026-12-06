package caspco.ir.scf.service;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.RefreshToken;
import caspco.ir.scf.model.User;
import caspco.ir.scf.exception.AuthenticationException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.repository.CompanyRepository;
import caspco.ir.scf.repository.RefreshTokenRepository;
import caspco.ir.scf.repository.UserRepository;
import caspco.ir.scf.service.api.ParsianApiService;
import caspco.ir.scf.util.LoggingUtil;
import caspco.ir.scf.util.Role;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static caspco.ir.scf.exception.ErrorCode.*;
import static caspco.ir.scf.exception.ExceptionLog.fmt;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthenticationService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;

    private final PasswordEncoder passwordEncoder;
    private final ParsianApiService parsianApiService;
    private final CaptchaService captchaService;

//    private final CompanyRepository companyRepository;


    private static final int MAX_FAILED_ATTEMPTS = 5;


    @Transactional(readOnly = true)
    public UsersListResponse getUsersByMobileAndNationalCode(String mobile, String nationalCode, String captchaId, String captchaAnswer) {
        log.info("Getting users by mobile: {} and nationalCode: {}", mobile, nationalCode);

        // Validate captcha first
        if (!captchaService.validateCaptcha(captchaId, captchaAnswer)) {
            log.warn("Invalid captcha for mobile: {}", mobile);
            throw new BaseException(ErrorCode.INVALID_CAPTCHA.getMessage(), ErrorCode.INVALID_CAPTCHA.getCode(),
                    fmt("getUsersByMobileAndNationalCode mobile=%s nationalCode=%s captchaId=%s", mobile, nationalCode, captchaId));
        }

        List<User> users = userRepository.findAllByMobileAndNationalCode(mobile, nationalCode);

        if (users.isEmpty()) {
//            throw new AuthenticationException(ErrorCode.USER_NOT_FOUND);
            throw new BaseException(ErrorCode.USER_NOT_FOUND.getMessage(), ErrorCode.USER_NOT_FOUND.getCode(),
                    fmt("getUsersByMobileAndNationalCode mobile=%s nationalCode=%s users=0", mobile, nationalCode));
        }

        // Filter active and unlocked users
        List<User> activeUsers = users.stream()
                .filter(this::isUserActive)
                .filter(user -> !isUserLocked(user))
                .toList();

        if (activeUsers.isEmpty()) {
            throw new BaseException(ErrorCode.USER_INACTIVE.getMessage(), ErrorCode.USER_INACTIVE.getCode(),
                    fmt("getUsersByMobileAndNationalCode mobile=%s nationalCode=%s totalUsers=%s activeAfterFilter=0",
                            mobile, nationalCode, users.size()));
//            throw new AuthenticationException(ErrorCode.USER_INACTIVE);
        }


        SendOtp sendOtp = new SendOtp(mobile);

        SendOtpResponse sendOtpResponse = parsianApiService.sendOtp(sendOtp);

        if (sendOtpResponse.getServiceStatus() != 0) {
            throw new BaseException(SENDOTP_ERROR.getMessage(), SENDOTP_ERROR.getCode(),
                    fmt("getUsersByMobileAndNationalCode mobile=%s parsianServiceStatus=%s", mobile, sendOtpResponse.getServiceStatus()));
        }


        // If only one user, return it directly (no selection needed)
        if (activeUsers.size() == 1) {
            User user = activeUsers.get(0);
            UserSelectionDTO userDTO = buildUserSelectionDTO(user);
            return UsersListResponse.builder()
                    .requiresSelection(false)
                    .users(java.util.List.of(userDTO))
                    .challengeKey(sendOtpResponse.getChallengeKey())
                    .build();
        }

        // Multiple users - return list for selection
        List<UserSelectionDTO> userDTOs = activeUsers.stream()
                .map(this::buildUserSelectionDTO)
                .toList();

        return UsersListResponse.builder()
                .requiresSelection(true)
                .users(userDTOs)
                .challengeKey(sendOtpResponse.getChallengeKey())
                .build();
    }

    private UserSelectionDTO buildUserSelectionDTO(User user) {
        String roleName = getUserRole(user);

        String companyName = null;
        if (user.getCompany() != null) {
            companyName = user.getCompany().getName();
        }

        return UserSelectionDTO.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .companyName(companyName)
                .companyId(user.getCompanyId())
                .roleName(roleName)
                .nationalId(user.getCompany().getNationalId())
                .build();
    }

    @Transactional
    public LoginResponse loginWithPassword(String username, String password, HttpServletRequest request) {
        return loginWithPassword(username, password, null, request);
    }


    @Transactional
    public BranchLoginOtpSentResponse branchRequestOtpForBranchLogin(
            String username,
            String password,
            String captchaId,
            String captchaAnswer,
            HttpServletRequest request) {
        log.info("Branch login request-OTP Username: {}", username);

        try {
            if (!captchaService.validateCaptcha(captchaId, captchaAnswer)) {
                log.warn("Invalid captcha for branch login username: {}", username);
                throw new BaseException(ErrorCode.INVALID_CAPTCHA.getMessage(), ErrorCode.INVALID_CAPTCHA.getCode());
            }

            User user = loadBranchUserAfterPasswordCheck(username, password);

            String mobile = user.getMobile();
            if (mobile == null || mobile.isBlank()) {
                log.warn("Branch user has no mobile for OTP: {}", username);
                throw new BaseException(ErrorCode.INVALID_REQUEST.getMessage(), ErrorCode.INVALID_REQUEST.getCode());
            }

            SendOtp sendOtp = new SendOtp(mobile.trim());
            SendOtpResponse sendOtpResponse = parsianApiService.sendOtp(sendOtp);

            if (sendOtpResponse.getServiceStatus() != 0) {
                throw new BaseException(SENDOTP_ERROR.getMessage(), SENDOTP_ERROR.getCode(),
                        fmt("branchRequestOtpForBranchLogin username=%s userId=%s parsianServiceStatus=%s",
                                username, user.getUserId(), sendOtpResponse.getServiceStatus()));
            }

            log.info("Branch login OTP sent Username: {} UserId: {}", username, user.getUserId());
            return BranchLoginOtpSentResponse.builder()
                    .challengeKey(sendOtpResponse.getChallengeKey())
                    .userId(user.getUserId())
                    .build();
        } catch (AuthenticationException ex) {
            LoggingUtil.logException(this.getClass().getSimpleName(), "branchRequestOtpForBranchLogin", ex, username);
            throw ex;
        }
    }


    @Transactional
    public LoginResponse branchVerifyOtpAndLogin(
            String username,
            String otp,
            String challengeKey,
            BigDecimal userId,
            HttpServletRequest request) {
        log.info("Branch login verify-OTP Username: {}", username);

        try {
            User user = resolveBranchUserForOtpStep(username, userId);

            if (!isUserActive(user)) {
                throw new AuthenticationException(ErrorCode.USER_INACTIVE);
            }
            if (isUserLocked(user)) {
                throw new AuthenticationException(ErrorCode.USER_LOCKED);
            }
            if (user.getRoleId() == null
                    || (!user.getRoleId().equals(BigDecimal.ONE) && !user.getRoleId().equals(BigDecimal.valueOf(2)))) {
                throw new AuthenticationException(ErrorCode.FORBIDDEN);
            }

            String mobile = user.getMobile();
            if (mobile == null || mobile.isBlank()) {
                throw new AuthenticationException(ErrorCode.INVALID_REQUEST);
            }

            ValidateOtp validateOtp = new ValidateOtp(mobile.trim(), challengeKey, otp);
            ValidateOtpResponse validateOtpResponse = parsianApiService.validatOtp(validateOtp);

            if (!validateOtpResponse.isResult()) {
                throw new BaseException(VALIDATEOTP_ERROR.getMessage(), VALIDATEOTP_ERROR.getCode(),
                        fmt("branchVerifyOtpAndLogin username=%s userId=%s validateOtpResult=%s",
                                username, userId, validateOtpResponse.isResult()));
            }

            user.setFailedAttempts(BigDecimal.ZERO);
            user.setLastLoginDate(LocalDateTime.now());
            userRepository.save(user);

            log.info("Branch login successful after OTP Username: {} UserId: {}", username, user.getUserId());
            return generateTokenResponse(user);
        } catch (AuthenticationException ex) {
            LoggingUtil.logException(this.getClass().getSimpleName(), "branchVerifyOtpAndLogin", ex, username);
            throw ex;
        }
    }

    private User loadBranchUserAfterPasswordCheck(String username, String password) {
        java.util.List<User> users = userRepository.findAllByUsername(username);

        if (users.isEmpty()) {
            throw new AuthenticationException(ErrorCode.USER_NOT_FOUND);
        }

        if (users.size() > 1) {
            log.error("Multiple users found for username: {} - userId required", username);
            throw new BaseException(ErrorCode.INVALID_CREDENTIALS.getMessage(), ErrorCode.INVALID_CREDENTIALS.getCode());
        }

        User user = users.get(0);

        if (!isUserActive(user)) {
            throw new BaseException(ErrorCode.USER_INACTIVE.getMessage(), ErrorCode.USER_INACTIVE.getCode());
        }

        if (isUserLocked(user)) {
            throw new BaseException(ErrorCode.USER_LOCKED.getMessage(), ErrorCode.USER_LOCKED.getCode());
        }

        if (user.getRoleId() == null
                || (!user.getRoleId().equals(BigDecimal.ONE) && !user.getRoleId().equals(BigDecimal.valueOf(2)))) {
            log.warn("Branch login denied for username: {} - Invalid role ID: {}", username, user.getRoleId());
            throw new BaseException(ErrorCode.FORBIDDEN.getMessage(), ErrorCode.FORBIDDEN.getCode());
        }

        if (user.getPasswordHash() == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            incrementFailedAttempts(user);
            log.warn("Branch login failed Username: {} Reason: Invalid password", username);
            throw new BaseException(ErrorCode.INVALID_CREDENTIALS.getMessage(), ErrorCode.INVALID_CREDENTIALS.getCode());
        }

        return user;
    }

    private User resolveBranchUserForOtpStep(String username, BigDecimal userId) {
        if (userId != null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new AuthenticationException(ErrorCode.INVALID_CREDENTIALS));
            if (!username.equals(user.getUsername())) {
                throw new BaseException(ErrorCode.INVALID_CREDENTIALS.getMessage(), ErrorCode.INVALID_CREDENTIALS.getCode());
            }
            return user;
        }

        java.util.List<User> users = userRepository.findAllByUsername(username);
        if (users.isEmpty()) {
            throw new BaseException(ErrorCode.INVALID_CREDENTIALS.getMessage(), ErrorCode.INVALID_CREDENTIALS.getCode());
        }
        if (users.size() > 1) {
            log.error("Multiple users for username: {} - userId required", username);
            throw new BaseException(ErrorCode.INVALID_CREDENTIALS.getMessage(), ErrorCode.INVALID_CREDENTIALS.getCode());
        }
        return users.get(0);
    }


    @Transactional
    public LoginResponse loginWithPassword(String username, String password, BigDecimal userId, HttpServletRequest request) {
        log.info("Login attempt  Username: {}  Password: {}", username, "***MASKED***");

        try {
            User user;

            // If userId is provided, use it to find the specific user
            if (userId != null) {
                user = userRepository.findById(userId)
                        .orElseThrow(() -> new AuthenticationException(ErrorCode.INVALID_CREDENTIALS));

                // Verify username matches
                if (!user.getUsername().equals(username)) {
                    throw new BaseException(ErrorCode.INVALID_CREDENTIALS.getMessage(), ErrorCode.INVALID_CREDENTIALS.getCode());
                }
            } else {
                // No userId provided - check if multiple users exist
                java.util.List<User> users = userRepository.findAllByUsername(username);

                if (users.isEmpty()) {
                    throw new BaseException(ErrorCode.INVALID_CREDENTIALS.getMessage(), ErrorCode.INVALID_CREDENTIALS.getCode());
                }

                if (users.size() > 1) {
                    // Multiple users - need userId for selection
                    log.warn("Multiple users found for username: {} - userId required", username);
                    throw new BaseException(ErrorCode.INVALID_CREDENTIALS.getMessage(), ErrorCode.INVALID_CREDENTIALS.getCode());
                }

                user = users.get(0);
            }

            // Check if user is active
            if (!isUserActive(user)) {

                throw new BaseException(ErrorCode.USER_INACTIVE.getMessage(), ErrorCode.USER_INACTIVE.getCode());
            }

            // Check if user is locked
            if (isUserLocked(user)) {

                throw new BaseException(ErrorCode.USER_LOCKED.getMessage(), ErrorCode.USER_LOCKED.getCode());
            }

            // Verify password
            if (user.getPasswordHash() == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
                incrementFailedAttempts(user);
                log.warn("Login failed Username: {} Reason: Invalid password", username);
                throw new BaseException(ErrorCode.INVALID_CREDENTIALS.getMessage(), ErrorCode.INVALID_CREDENTIALS.getCode());
            }

            // Reset failed attempts on successful login
            user.setFailedAttempts(BigDecimal.ZERO);
            user.setLastLoginDate(LocalDateTime.now());
            userRepository.save(user);

            log.info("Login successful Username: {} UserId: {}", username, user.getUserId());
            return generateTokenResponse(user);
        } catch (AuthenticationException ex) {
            LoggingUtil.logException(this.getClass().getSimpleName(), "loginWithPassword", ex, username);
            throw ex;
        }
    }

    @Transactional
    public OtpResponse requestOtp(String mobile, String nationalCode) {
        log.info("OTP request Mobile: {} NationalCode: {}", mobile, nationalCode);

        try {
            java.util.List<User> users = userRepository.findAllByMobileAndNationalCode(mobile, nationalCode);

            if (users.isEmpty()) {
                throw new AuthenticationException(USER_NOT_FOUND);
            }

            // Get first active user (for OTP sending - OTP will be sent to mobile)
            User user = users.stream()
                    .filter(this::isUserActive)
                    .filter(u -> !isUserLocked(u))
                    .findFirst()
                    .orElseThrow(() -> new AuthenticationException(ErrorCode.USER_INACTIVE));

            if (!isUserActive(user)) {
                throw new AuthenticationException(ErrorCode.USER_INACTIVE);
            }

            if (isUserLocked(user)) {
                throw new AuthenticationException(ErrorCode.USER_LOCKED);
            }

            // Generate and store OTP
//            String otp = otpService.generateOtp();
//            user.setOtpCode(otp);
//            user.setOtpExpiry(otpService.generateOtpExpiry());
            userRepository.save(user);

            String otp = "";

            // In production, send OTP via SMS/Email
            log.info("OTP generated Mobile: {} OTP: {}", mobile, otp);

            return OtpResponse.builder()
                    .otp(otp) // Remove this in production
                    .build();
        } catch (AuthenticationException ex) {
            LoggingUtil.logException(this.getClass().getSimpleName(), "requestOtp", ex, mobile);
            throw ex;
        }
    }

    @Transactional
    public LoginResponse loginWithOtp(String mobile, String nationalCode, String otp, BigDecimal userId,
                                      String challengeKey, HttpServletRequest request) {
        log.info("OTP login attempt  Mobile: {}  NationalCode: {}  OTP: {}", mobile, nationalCode, "***MASKED***");

        try {
            User user;

            // If userId is provided, use it to find the specific user
            if (userId != null) {
                user = userRepository.findById(userId)
                        .orElseThrow(() -> new AuthenticationException(ErrorCode.INVALID_CREDENTIALS));

                // Verify mobile and nationalCode match
                if (!user.getMobile().equals(mobile) || !user.getNationalCode().equals(nationalCode)) {
                    throw new AuthenticationException(ErrorCode.INVALID_CREDENTIALS);
                }
            } else {
                // No userId provided - check if multiple users exist
                java.util.List<User> users = userRepository.findAllByMobileAndNationalCode(mobile, nationalCode);

                if (users.isEmpty()) {
                    throw new AuthenticationException(ErrorCode.INVALID_CREDENTIALS);
                }

                if (users.size() > 1) {
                    // Multiple users - need userId for selection
                    log.error("Multiple users found for mobile: {} and nationalCode: {} - userId required", mobile, nationalCode);
                    throw new AuthenticationException(ErrorCode.INVALID_CREDENTIALS);
                }

                user = users.get(0);
            }

            if (!isUserActive(user)) {
                throw new AuthenticationException(ErrorCode.USER_INACTIVE);
            }

            if (isUserLocked(user)) {
                throw new AuthenticationException(ErrorCode.USER_LOCKED);
            }


            ValidateOtp validateOtp = new ValidateOtp(mobile,
                    challengeKey,
                    otp);

            ValidateOtpResponse validateOtpResponse = parsianApiService.validatOtp(validateOtp);

            if (!validateOtpResponse.isResult()) {
                throw new BaseException(VALIDATEOTP_ERROR.getMessage(), VALIDATEOTP_ERROR.getCode(),
                        fmt("loginWithOtp mobile=%s userId=%s validateOtpResult=%s",
                                mobile, user.getUserId(), validateOtpResponse.isResult()));
            }

            user.setFailedAttempts(BigDecimal.ZERO);
            user.setLastLoginDate(LocalDateTime.now());
            userRepository.save(user);

            log.info("OTP login successful Mobile: {} UserId: {}", mobile, user.getUserId());
            return generateTokenResponse(user);
        } catch (AuthenticationException ex) {
            LoggingUtil.logException(this.getClass().getSimpleName(), "loginWithOtp", ex, mobile);
            throw ex;
        }
    }


//    @Transactional
//    public LoginResponse ssoLogin(String token, HttpServletRequest request) {
//        log.info("ssoLogin attempt  Username: {}  Password: {}", token, "***MASKED***");
//
//        try {
//
//
//            // If userId is provided, use it to find the specific user
//            if (token == null) {
//                throw new AuthenticationException(ErrorCode.INVALID_CREDENTIALS);
//            }
//            SsoLoginRequest ssoLoginRequest = new SsoLoginRequest(token);
//            SsoLoginResponse ssoLogin = parsianApiService.getSsoLogin(ssoLoginRequest);
//
//            Optional<Company> byNationalId = companyRepository.findByNationalId(ssoLogin.getEccoCode());
//
//            if (!byNationalId.isPresent()) {
//                throw new AuthenticationException(ErrorCode.USER_INACTIVE);
//            }
//
//            Company company = byNationalId.get();
//
//            // Check if user is active
//            if (company.getIsProvider() != 1) {
//                throw new AuthenticationException(ErrorCode.USER_INACTIVE);
//            }
//
//
//            log.info("ssoLogin successful Useid: {} BranchCode: {}", ssoLogin.getUseid(), ssoLogin.getBranchCode());
//            User user = new User();
//            user.setUserId(BigDecimal.valueOf(ssoLogin.getUseid()));
//            user.setCompany(company);
//            user.setName(ssoLogin.getName());
//            user.setFamily(ssoLogin.getFamily());
//            user.setRoleId(BigDecimal.valueOf(2));
//            user.setUsername(ssoLogin.getUsername());
//
//
//            return generateTokenResponse(user);
//        } catch (AuthenticationException ex) {
//            LoggingUtil.logException(this.getClass().getSimpleName(), "ssoLogin", ex, token);
//            throw ex;
//        }
//    }

    @Transactional
    public LoginResponse refreshToken(String refreshTokenString, HttpServletRequest request) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(refreshTokenString)
                .orElseThrow(() -> new AuthenticationException(ErrorCode.INVALID_REFRESH_TOKEN));

        if (refreshToken.getRevoked()) {
            throw new AuthenticationException(ErrorCode.REVOKED_REFRESH_TOKEN);
        }

        if (refreshToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new AuthenticationException(ErrorCode.EXPIRED_REFRESH_TOKEN);
        }

        User user = userRepository.findById(refreshToken.getUserId())
                .orElseThrow(() -> new AuthenticationException(USER_NOT_FOUND));

        if (!isUserActive(user)) {
            throw new AuthenticationException(ErrorCode.USER_INACTIVE);
        }

        if (isUserLocked(user)) {
            throw new AuthenticationException(ErrorCode.USER_LOCKED);
        }

        // Generate new tokens
        String role = getUserRole(user);
        String newAccessToken = jwtService.generateAccessToken(
                user.getUsername(),
                user.getUserId().longValue(),
                user.getCompanyId() != null ? user.getCompanyId().longValue() : null,
                role,
                user.getBranchId() != null ? user.getBranchId().longValue() : null
        );

        String newRefreshToken = jwtService.generateRefreshToken(user.getUsername());

        // Update refresh token
        refreshToken.setToken(newRefreshToken);
        refreshToken.setExpiryDate(LocalDateTime.now().plusDays(1));
        refreshTokenRepository.save(refreshToken);

        return LoginResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .expiresIn(3600L)
                .build();
    }

    @Transactional
    public void logout(String refreshTokenString, HttpServletRequest request) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(refreshTokenString)
                .orElse(null);

        if (refreshToken != null) {
            refreshToken.setRevoked(true);
            refreshTokenRepository.save(refreshToken);
        }
    }

    public LoginResponse generateTokenResponse(User user) {
        String role = getUserRole(user);
        String accessToken = jwtService.generateAccessToken(
                String.join(" ", user.getName(), user.getFamily()),
                user.getUserId().longValue(),
                user.getCompanyId() != null ? user.getCompanyId().longValue() : null,
                role,
                user.getBranchId() != null ? user.getBranchId().longValue() : null

        );

        String refreshToken = jwtService.generateRefreshToken(user.getUsername());

        // Save refresh token
        RefreshToken refreshTokenEntity = RefreshToken.builder()
                .userId(user.getUserId())
                .token(refreshToken)
                .expiryDate(LocalDateTime.now().plusHours(3))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshTokenEntity);

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(3600L) // 1 hour in seconds
                .build();
    }

    private boolean isUserActive(User user) {
        return user.getIsActive() != null && user.getIsActive().equals(BigDecimal.ONE);
    }

    private boolean isUserLocked(User user) {
        return user.getIsLocked() != null && user.getIsLocked().equals(BigDecimal.ONE);
    }

    private void incrementFailedAttempts(User user) {
        BigDecimal attempts = user.getFailedAttempts() != null
                ? user.getFailedAttempts().add(BigDecimal.ONE)
                : BigDecimal.ONE;
        user.setFailedAttempts(attempts);

        // Lock account after max failed attempts
        if (attempts.intValue() >= MAX_FAILED_ATTEMPTS) {
            user.setIsLocked(BigDecimal.ONE);
        }

        userRepository.save(user);
    }

    private String getUserRole(User user) {
        if (user.getRoleId() == null) {
            return null;
        }
        try {
            Role role = Role.fromRoleId(user.getRoleId());
            return role != null ? role.getValue() : null;
        } catch (IllegalArgumentException e) {
            log.warn("Unknown roleId: {} for user: {}", user.getRoleId(), user.getUsername());
            return null;
        }
    }
}

