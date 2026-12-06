package caspco.ir.scf.controller;

import caspco.ir.scf.config.IecProperties;
import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.service.BaratService;
import caspco.ir.scf.service.api.ParsianApiService;
import caspco.ir.scf.service.RegistrationService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static caspco.ir.scf.exception.ErrorCode.CREATE_USER_OK;
import static caspco.ir.scf.exception.ErrorCode.SENDOTP_OK;

@RestController
@RequestMapping("/api/user/v1/registration")
@RequiredArgsConstructor
@CrossOrigin("*")
@Slf4j
public class RegistrationController {

    private final RegistrationService registrationService;
    private final BaratService baratService;
    private final IecProperties iecProperties;
    private final ParsianApiService parsianApiService;

    /**
     * Step 1: Request OTP for registration
     * User provides mobile and national code, server sends OTP to mobile
     */
    @PostMapping("/registerRequest")
    @Operation(summary = "مرجله اول ثبت نام")
    public ResponseEntity<BaseResponse<SendOtpResponse>> requestRegistrationOtp(
            @Valid @RequestBody RegistrationOtpRequest request) {
        SendOtpResponse sendOtpResponse = registrationService.requestRegistration(request);
        return ResponseEntity.ok(BaseResponse.success(SENDOTP_OK.getMessage(), sendOtpResponse));
    }

    /**
     * Step 2: Validate OTP for registration
     * User provides mobile and OTP, server validates OTP
     */
    @PostMapping("/registerComplete")
    @Operation(summary = "مرجله دوم ثبت نام")
    public ResponseEntity<BaseResponse<?>> validateRegistrationOtp(
            @Valid @RequestBody ValidateRegistrationOtpRequest request) {
//        UserResponseDTO userResponseDTO = registrationService.requestRegistrationComplete(request);
        LoginResponse loginResponse = registrationService.requestRegistrationComplete(request);
        return ResponseEntity.ok(BaseResponse.success(CREATE_USER_OK.getMessage(), loginResponse));
    }


    @PostMapping(value = "/iecPayConfirm", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @Operation(summary = "دریافت تاییدیه درگاه پرداخت")
    public void payConfirm(
            HttpServletResponse response,
            @RequestParam(required = false) Map<String, String> form,
            HttpServletRequest request) throws IOException {
        String base = iecProperties.getSfcPaymanetResult().trim();
        String redirectUrl;
        try {


            IECPayTransactionDto dto = IECPayTransactionDto.fromUrlEncodedForm(form);
            log.error("iecPayConfirm request={}", dto);
            ConfirmResponseDTO confirm = baratService.payConfirm(dto);
            redirectUrl = buildPaymentStatusRedirect(base, confirm);
        } catch (BaseException e) {
            log.error("iecPayConfirm: {}", e.getMessage());
            redirectUrl = buildPaymentStatusRedirect(base,
                    ConfirmResponseDTO.builder()
                            .isSuccess(false)
                            .message(e.getMessage())
                            .build());
        }

        log.info("iecPayConfirm redirect to {}", redirectUrl);
        // Never URL-encode the full string — servlet treats http%3A%2F%2F... as a relative path.
        response.sendRedirect(redirectUrl);
    }


    private static String buildPaymentStatusRedirect(String base, ConfirmResponseDTO c) {
        StringBuilder sb = new StringBuilder(base);
        boolean first = !base.contains("?");
        first = appendQueryParam(sb, first, "isSuccess", Boolean.toString(c.isSuccess()));
        first = appendQueryParam(sb, first, "msg", c.getMessage() == null ? "" : c.getMessage());
        if (c.isSuccess()) {
            first = appendQueryParam(sb, first, "amount",
                    c.getAmount() != null ? c.getAmount().toPlainString() : "");
            first = appendQueryParam(sb, first, "rrn", c.getRrn() != null ? String.valueOf(c.getRrn()) : "");
            first = appendQueryParam(sb, first, "trace", c.getTrace() != null ? String.valueOf(c.getTrace()) : "");
            first = appendQueryParam(sb, first, "date",
                    c.getPayDate() != null ? c.getPayDate().toString() : "");
        }
        return sb.toString();
    }

    private static boolean appendQueryParam(StringBuilder sb, boolean first, String key, String rawValue) {
        sb.append(first ? '?' : '&');
        sb.append(URLEncoder.encode(key, StandardCharsets.UTF_8));
        sb.append('=');
        sb.append(URLEncoder.encode(rawValue == null ? "" : rawValue, StandardCharsets.UTF_8));
        return false;
    }

//    @GetMapping("/cif")
//    @Operation(summary = "اطلاعات مشتری")
//    public ResponseEntity<BaseResponse<?>> getCif() {
//
//        GetAllWithdrawalConditionCustomersRequest allWithdrawalConditionCustomersRequest =
//                new GetAllWithdrawalConditionCustomersRequest("00101250537004");
//
//        GetAllWithdrawalConditionCustomersResponse allWithdrawalConditionCustomers =
//                parsianApiService.getAllWithdrawalConditionCustomers(allWithdrawalConditionCustomersRequest);
//
////        CifDTO.builder().cif(allWithdrawalConditionCustomers.getConditionCustomerHeaderDtoList().get(0)).build();
////        GetCustomerInfoResponseDTO customerInfo = parsianApiService.getCustomerInfo(CifDTO.builder().cif("00101250537004").build());
//        return ResponseEntity.ok(BaseResponse.success(CREATE_USER_OK.getMessage(), null));
//    }

}
