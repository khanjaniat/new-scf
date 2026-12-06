package caspco.ir.scf.service;


import caspco.ir.scf.config.DigitalSignatureProperties;
import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.service.api.ExternalApiCallService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static caspco.ir.scf.exception.ErrorCode.INVALID_REQUEST;
import static caspco.ir.scf.exception.ErrorCode.SHAHKAR_API_ERROR;
import static caspco.ir.scf.exception.ExceptionLog.fmt;

@Slf4j
@Service
@RequiredArgsConstructor
public class DigitalSignatureApiService {

    private final ExternalApiCallService externalApiCallService;
    //    private final OAuth2TokenService oAuth2TokenService;
    private final DigitalSignatureProperties digitalSignatureProperties;
    private final ObjectMapper objectMapper;


    private Mono<DigitalSignatureCheckUserResponse> checkUser(DigitalSignatureRegister request) {
        try {
            String endpoint = "/api/v1/thp/checkUser";
            String url = digitalSignatureProperties.getUrl() + endpoint;


//            // Get OAuth2 token
//            String accessToken = oAuth2TokenService.getAccessToken();
//            if (accessToken == null || accessToken.isEmpty()) {
//                return Mono.error(new RuntimeException("OAuth2 token is not available"));
//            }


            // Prepare headers
            Map<String, String> headers = prepareAuthHeaders();

            log.info("DigitalSignatureApiService: Calling checkUser CallReferenceId: {}", request.getNationalCode());

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("DigitalSignatureApiService: checkUser successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, DigitalSignatureCheckUserResponse.class);
                        } else {
                            log.error("DigitalSignatureApiService: checkUser failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new BaseException(SHAHKAR_API_ERROR.getMessage(), SHAHKAR_API_ERROR.getCode(),
                                    fmt("checkUser http=%s nationalCode=%s", apiResponse.getHttpcode(), request.getNationalCode()));
                        }
                    })
                    .doOnSuccess(
                            response -> log.info("DigitalSignatureApiService: checkUser successful  CallReferenceId: {}",
                                    request.getNationalCode())
                    )
                    .doOnError(
                            error -> log.error("DigitalSignatureApiService: checkUser error  CallReferenceId: {}  Error: {}",
                                    request.getNationalCode(), error.getMessage())
                    );

        } catch (Exception e) {
            log.error("DigitalSignatureApiService: Error preparing checkUser request  Error: {}", e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public DigitalSignatureCheckUserResponse getCheckUser(DigitalSignatureRegister request) {
        return checkUser(request).block();
    }


    private Mono<DigitalSignatureValidateTokenResponse> validateToken(
            String token,
            String mobileNumber,
            String nationalCode,
            boolean isDark) {
        try {
            String base = digitalSignatureProperties.getUrl() + "/api/v1/thp/validateToken";
            String url = UriComponentsBuilder.fromUriString(base)
                    .queryParam("token", token)
                    .queryParam("mobileNumber", mobileNumber)
                    .queryParam("nationalCode", nationalCode)
                    .queryParam("isdark", isDark)
                    .build()
                    .encode()
                    .toUriString();

            Map<String, String> headers = prepareAuthHeaders();

            log.info("DigitalSignatureApiService: POST validateToken nationalCode={}", nationalCode);

            return externalApiCallService.postWithHeaders(url, Collections.emptyMap(), headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.debug("DigitalSignatureApiService: validateToken HttpStatus [{}] body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            return externalApiCallService.castToDto(
                                    apiResponse, DigitalSignatureValidateTokenResponse.class);
                        }
                        log.error("DigitalSignatureApiService: validateToken failed HttpStatus [{}] body [{}]",
                                apiResponse.getHttpcode(), apiResponse.getBody());
                        throw new BaseException(SHAHKAR_API_ERROR.getMessage(), SHAHKAR_API_ERROR.getCode(),
                                fmt("validateToken http=%s nationalCode=%s", apiResponse.getHttpcode(), nationalCode));
                    })
                    .doOnSuccess(r -> log.info("DigitalSignatureApiService: validateToken success={}",
                            r != null ? r.getSuccess() : null))
                    .doOnError(e -> log.error("DigitalSignatureApiService: validateToken error: {}", e.getMessage()));

        } catch (Exception e) {
            log.error("DigitalSignatureApiService: Error preparing validateToken: {}", e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public DigitalSignatureValidateTokenResponse getValidateToken(
            String token,
            String mobileNumber,
            String nationalCode,
            boolean isDark) {
        return validateToken(token, mobileNumber, nationalCode, isDark).block();
    }


    private Mono<ThpSignFileResponse> thpSignFile(
            byte[] unsignedPdfBytes,
            String mobileNumber,
            String nationalCode,
            String password,
            String docNote) {
        try {
            if (unsignedPdfBytes == null || unsignedPdfBytes.length == 0) {
                return Mono.error(new BaseException("فایل قرارداد خالی است", INVALID_REQUEST.getCode(),
                        fmt("thpSignFile emptyPdf")));
            }
            if (digitalSignatureProperties.getUrl() == null || digitalSignatureProperties.getUrl().isBlank()) {
                return Mono.error(new BaseException("آدرس سرویس امضای دیجیتال پیکربندی نشده است", INVALID_REQUEST.getCode(),
                        fmt("thpSignFile urlBlank")));
            }
            if (digitalSignatureProperties.getUsername() == null || digitalSignatureProperties.getUsername().isBlank()
                    || digitalSignatureProperties.getPassword() == null || digitalSignatureProperties.getPassword().isBlank()) {
                return Mono.error(new BaseException("نام کاربری یا رمز سرویس امضای دیجیتال پیکربندی نشده است",
                        INVALID_REQUEST.getCode(),
                        fmt("thpSignFile authBlank")));
            }

            String base = digitalSignatureProperties.getUrl().trim();
            if (base.endsWith("/")) {
                base = base.substring(0, base.length() - 1);
            }
            String url = base + "/api/v1/thp/signFile";

            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("mobileNumber", mobileNumber != null ? mobileNumber.trim() : "");
            meta.put("nationalCode", nationalCode != null ? nationalCode.trim() : "");
            meta.put("password", password != null ? password : "");
            meta.put("docNote", docNote != null && !docNote.isBlank() ? docNote.trim() : "برات");
            String metadataJson = objectMapper.writeValueAsString(meta);

            log.info("DigitalSignatureApiService: Calling signFile nationalCode={}", nationalCode);

            return externalApiCallService.postMultipartMetadataAndFile(
                            url,
                            metadataJson,
                            unsignedPdfBytes,
                            "contract.pdf",
                            prepareBasicAuthHeadersForMultipart())
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.debug("DigitalSignatureApiService: signFile HttpStatus [{}] body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            return externalApiCallService.castToDto(
                                    apiResponse, ThpSignFileResponse.class);
                        }
                        log.error("DigitalSignatureApiService: signFile failed HttpStatus [{}] body [{}]",
                                apiResponse.getHttpcode(), apiResponse.getBody());
                        throw new BaseException(SHAHKAR_API_ERROR.getMessage(), SHAHKAR_API_ERROR.getCode(),
                                fmt("signFile http=%s nationalCode=%s", apiResponse.getHttpcode(), nationalCode));
                    })
                    .doOnSuccess(r -> log.info("DigitalSignatureApiService: signFile success={}",
                            r != null ? r.getSuccess() : null))
                    .doOnError(e -> log.error("DigitalSignatureApiService: signFile error: {}", e.getMessage()));

        } catch (JsonProcessingException e) {
            log.error("DigitalSignatureApiService: Error preparing signFile metadata: {}", e.getMessage(), e);
            return Mono.error(new BaseException("خطا در ساخت متادیتای امضا", INVALID_REQUEST.getCode(),
                    fmt("thpSignFile jsonError %s", e.getMessage())));
        } catch (Exception e) {
            log.error("DigitalSignatureApiService: Error preparing signFile request: {}", e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public ThpSignFileResponse thpSignFileBlocking(
            byte[] unsignedPdfBytes,
            String mobileNumber,
            String nationalCode,
            String password,
            String docNote) {
        return thpSignFile(unsignedPdfBytes, mobileNumber, nationalCode, password, docNote)
                .block();
    }


    private Map<String, String> prepareBasicAuthHeadersForMultipart() {
        String credentials = digitalSignatureProperties.getUsername() + ":" + digitalSignatureProperties.getPassword();
        String basicToken = Base64.getEncoder().encodeToString(
                credentials.getBytes(StandardCharsets.UTF_8));
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Basic " + basicToken);
        headers.put("Accept", "*/*");
        return headers;
    }

    private Map<String, String> prepareAuthHeaders() {
        String credentials = digitalSignatureProperties.getUsername() + ":" + digitalSignatureProperties.getPassword();
        String basicToken = Base64.getEncoder().encodeToString(
                credentials.getBytes(StandardCharsets.UTF_8));

        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Basic " + basicToken);
        headers.put("Accept", "*/*");
        headers.put("Content-Type", MediaType.APPLICATION_JSON_VALUE);
        return headers;
    }

}
