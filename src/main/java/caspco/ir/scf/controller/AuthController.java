package caspco.ir.scf.controller;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.AuthenticationException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.service.AuthenticationService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static caspco.ir.scf.exception.ErrorCode.*;

@RestController
@RequestMapping("/api/authoriz/v1")
@RequiredArgsConstructor
@CrossOrigin("*")
@Slf4j
public class AuthController {

    private final AuthenticationService authenticationService;


    @PostMapping("/requestOtp")
    @Operation(summary = "مرحله اول ورود دو مرحله ای با رمز یکبار مصرف")
    public ResponseEntity<BaseResponse<UsersListResponse>> getUsersByMobileAndNationalCode(
            @Valid @RequestBody MobileAndNationalCodeRequest request) {
        try {
            UsersListResponse usersList = authenticationService.getUsersByMobileAndNationalCode(
                    request.getMobile(),
                    request.getNationalCode(),
                    request.getCaptchaId(),
                    request.getCaptchaAnswer());
            return ResponseEntity.ok(BaseResponse.success(SENDOTP_OK.getMessage(), usersList));
        } catch (AuthenticationException ex) {
            if (ErrorCode.USER_NOT_FOUND.getCode().equals(ex.getErrorCode())) {
                return ResponseEntity.status(HttpStatus.OK)
                        .body(BaseResponse.error(ex.getMessage(), ex.getErrorCode()));
            }
            throw ex;
        }
    }



    @PostMapping("/login")
    @Operation(summary = "مرحله دوم ورود دو مرحله ای با رمز یکبار مصرف")
    public ResponseEntity<BaseResponse<LoginResponse>> login(
            @Valid @RequestBody OtpLoginRequest request,
            HttpServletRequest httpRequest) {
        LoginResponse loginResponse = authenticationService.loginWithOtp(
                request.getMobile(),
                request.getNationalCode(),
                request.getOtp(),
                request.getUserId(),
                request.getChallengeKey(),
                httpRequest);
        return ResponseEntity.ok(BaseResponse.success(LOGIN_OK.getMessage(), loginResponse));
    }


    @PostMapping("/refresh")
    @Operation(summary = "بروز رسانی توکن")
    public ResponseEntity<BaseResponse<LoginResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest httpRequest) {
        LoginResponse loginResponse = authenticationService.refreshToken(request.getRefreshToken(), httpRequest);
        return ResponseEntity.ok(BaseResponse.success(loginResponse));
    }


    @PostMapping("/logout")
    @Operation(summary = "خروج از سیستم")
    public ResponseEntity<BaseResponse<Void>> logout(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest httpRequest) {
        authenticationService.logout(request.getRefreshToken(), httpRequest);
        return ResponseEntity.ok(BaseResponse.success(LOGOUT_OK.getMessage(), null));
    }



    @PostMapping("/branchLogin/requestOtp")
    @Operation(
            summary = "غیرفعال — ورود شعبه/ادمین از Keycloak",
            description = "این مسیر ورود داخلی (OTP) غیرفعال شده است. UI باید توکن RS256 را از Keycloak دریافت کند.",
            deprecated = true
    )
    public ResponseEntity<BaseResponse<BranchLoginOtpSentResponse>> branchLoginRequestOtp(
            @RequestBody BranchLoginSendOtpRequest request) {
        return ResponseEntity.status(HttpStatus.GONE)
                .body(BaseResponse.error(BRANCH_LOGIN_DISABLED.getMessage(), BRANCH_LOGIN_DISABLED.getCode()));
    }


    @PostMapping("/branchLogin/verifyOtp")
    @Operation(
            summary = "غیرفعال — ورود شعبه/ادمین از Keycloak",
            description = "این مسیر ورود داخلی (OTP) غیرفعال شده است. UI باید توکن RS256 را از Keycloak دریافت کند.",
            deprecated = true
    )
    public ResponseEntity<BaseResponse<LoginResponse>> branchLoginVerifyOtp(
            @RequestBody BranchLoginVerifyOtpRequest request) {
        return ResponseEntity.status(HttpStatus.GONE)
                .body(BaseResponse.error(BRANCH_LOGIN_DISABLED.getMessage(), BRANCH_LOGIN_DISABLED.getCode()));
    }

//    @GetMapping("/ssoLogin")
//    @Operation(summary = "لاگین کاربر شعبه با sso")
//    public ResponseEntity<BaseResponse<LoginResponse>> getCitiesByProvinceId(
//            @RequestParam("token") String token,  HttpServletRequest httpRequest) {
//        try {
//            log.info("ssoLogin for token: {}", token);
//            LoginResponse loginResponse =  authenticationService.ssoLogin(token,httpRequest);
//            return ResponseEntity.ok(BaseResponse.success(LOGIN_OK.getMessage(), loginResponse));
//        } catch (Exception e) {
//            log.error("Error ssoLogin for token: {}", token, e);
//            return ResponseEntity.badRequest()
//                    .body(BaseResponse.error(FAIL_GET_DATA_OK.getMessage()));
//        }
//    }


}

