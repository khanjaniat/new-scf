package caspco.ir.scf.service.api;

import caspco.ir.scf.config.BaratProperties;
import caspco.ir.scf.dto.*;
import caspco.ir.scf.service.schedule.OAuth2TokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;


@Slf4j
@Service
@RequiredArgsConstructor
public class BaratExternalService {

    private final ExternalApiCallService externalApiCallService;
    private final OAuth2TokenService oAuth2TokenService;
    private final BaratProperties baratProperties;
    private final ObjectMapper objectMapper;


    public Mono<GetBaratCodeResponse> getBaratCode(GetBaratCodeRequest request) {
        try {
            String endpoint = "/barat-test-live/1.0/getBaratCode";
            String url = baratProperties.getUrl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("BaratService: Calling get-barat-code  CallReferenceId: [{}] , url [{}]  request [{}]",
                    request.getCallReferenceId(), url, serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {

                        log.error("BaratService:  get-barat-code CallReferenceId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getCallReferenceId(), apiResponse.getHttpcode(), apiResponse.getBody());

                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, GetBaratCodeResponse.class);
                        } else {
                            log.error("BaratService: get-barat-code failed  Status: {}  Response: {}",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new RuntimeException("Failed to get barat code: " + apiResponse.getBody());
                        }
                    })
                    .doOnSuccess(response -> log.info("BaratService: get-barat-code successful  CallReferenceId: {}",
                            request.getCallReferenceId()))
                    .doOnError(error -> log.error("BaratService: get-barat-code error  CallReferenceId: {} request [{}] Error: {}",
                            request.getCallReferenceId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("BaratService: Error preparing get-barat-code request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public GetBaratCodeResponse getBaratCodeBlocking(GetBaratCodeRequest request) {
        return getBaratCode(request).block();
    }


    public Mono<GetBaratCodeResponse> cancelCode(CancelBaratCodeRequest request) {
        try {
            String endpoint = "/barat-test-live/1.0/cancelBaratCode";
            String url = baratProperties.getUrl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("BaratService: Calling cancelCode  CallReferenceId: {}  url [{}] request [{}]",
                    request.getCallReferenceId(), url, serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {


                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, GetBaratCodeResponse.class);
                        } else {
                            log.error("BaratService: cancelCode failed  Status: {}  Response: {}",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new RuntimeException("Failed to cancelCode: " + apiResponse.getBody());
                        }
                    })
                    .doOnSuccess(response -> log.info("BaratService: cancelCode successful  CallReferenceId: {}",
                            request.getCallReferenceId()))
                    .doOnError(error -> log.error("BaratService: cancelCode error  CallReferenceId: {} request [{}] Error: {}",
                            request.getCallReferenceId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("BaratService: Error preparing cancelCode request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public GetBaratCodeResponse getcancelCode(CancelBaratCodeRequest request) {
        return cancelCode(request).block();
    }


    public Mono<GetBaratCodeResponse> revokeTransferCode(RevokeTransferCodeRequest request) {
        try {
            String endpoint = "/barat-test-live/1.0/revokeTransferCode";
            String url = baratProperties.getUrl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("BaratService: Calling revokeTransferCode  CallReferenceId: {}  url [{}] request [{}]",
                    request.getCallReferenceId(), url, serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {


                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, GetBaratCodeResponse.class);
                        } else {
                            log.error("BaratService: revokeTransferCode failed  Status: {}  Response: {}",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new RuntimeException("Failed to revokeTransferCode: " + apiResponse.getBody());
                        }
                    })
                    .doOnSuccess(response -> log.info("BaratService: revokeTransferCode successful  CallReferenceId: {}",
                            request.getCallReferenceId()))
                    .doOnError(error -> log.error("BaratService: revokeTransferCode error  CallReferenceId: {} request [{}] Error: {}",
                            request.getCallReferenceId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("BaratService: Error preparing revokeTransferCode request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public GetBaratCodeResponse getrevokeTransferCode(RevokeTransferCodeRequest request) {
        return revokeTransferCode(request).block();
    }


    public Mono<BankTransferCodeResponse> getbankTransferCode(BankTransferCodeRequest request) {
        try {
            String endpoint = "/barat-test-live/1.0/bankTransferCode";
            String url = baratProperties.getUrl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("BaratService: Calling bank-transfer-code  CallReferenceId: {}  url [{}] request [{}]",
                    request.getCallReferenceId(), url, serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {

                        log.error("BaratService:  bank-transfer-code  CallReferenceId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getCallReferenceId(), apiResponse.getHttpcode(), apiResponse.getBody());

                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, BankTransferCodeResponse.class);
                        } else {
                            log.error("BaratService: bank-transfer-code failed  Status: {}  Response: {}",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new RuntimeException("Failed to bank-transfer-code: " + apiResponse.getBody());
                        }
                    })
                    .doOnSuccess(response -> log.info("BaratService:bank-transfer-code successful  CallReferenceId: {}",
                            request.getCallReferenceId()))
                    .doOnError(error -> log.error("BaratService: bank-transfer-code error  CallReferenceId: {} request [{}] Error: {}",
                            request.getCallReferenceId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("BaratService: Error preparing bank-transfer-code request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public BankTransferCodeResponse getbankTransferCodeBlocking(BankTransferCodeRequest request) {
        return getbankTransferCode(request).block();
    }


    public Mono<SettleBaratResponse> settleBarat(SettleBaratRequest request) {
        try {
            String endpoint = "/barat-test-live/1.0/settleBarat";
            String url = baratProperties.getUrl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("BaratService: Calling settleBarat  CallReferenceId: [{}] , url [{}]  request [{}]",
                    request.getCallReferenceId(), url, serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {

                        log.error("BaratService:  settleBarat CallReferenceId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getCallReferenceId(), apiResponse.getHttpcode(), apiResponse.getBody());

                        if (apiResponse.getHttpcode() == 200) {

                            return externalApiCallService.castToDto(apiResponse, SettleBaratResponse.class);
                        } else {
                            log.error("BaratService: settleBarat failed  Status: {}  Response: {}",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new RuntimeException("Failed to settleBarat: " + apiResponse.getBody());
                        }
                    })
                    .doOnSuccess(response -> log.info("BaratService: settleBarat successful  CallReferenceId: {}",
                            request.getCallReferenceId()))
                    .doOnError(error -> log.error("BaratService: settleBaraterror  CallReferenceId: {} request [{}] Error: {}",
                            request.getCallReferenceId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("BaratService: Error preparing settleBarat request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public Mono<Integer> nonComplianceBarat(NonComplianceBaratRequest request) {
        try {
            String endpoint = "/barat-test-live/1.0/non-compliance";
            String url = baratProperties.getUrl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("BaratService: Calling nonComplianceBarat  CallReferenceId: [{}] , url [{}]  request [{}]",
                    request.getCallReferenceId(), url, serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {

                        log.error("BaratService:  nonComplianceBarat CallReferenceId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getCallReferenceId(), apiResponse.getHttpcode(), apiResponse.getBody());

                        if (Objects.equals(apiResponse.getHttpcode(), 200)) {

                            return apiResponse.getHttpcode();
                        } else {
                            log.error("BaratService: nonComplianceBarat failed  Status: {}  Response: {}",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new RuntimeException("Failed to nonComplianceBarat: " + apiResponse.getHttpcode());
                        }
                    })
                    .doOnSuccess(response -> log.info("BaratService: nonComplianceBarat successful  CallReferenceId: {}",
                            request.getCallReferenceId()))
                    .doOnError(error -> log.error("BaratService: nonComplianceBaraterror  CallReferenceId: {} request [{}] Error: {}",
                            request.getCallReferenceId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("BaratService: Error preparing nonComplianceBarat request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public SettleBaratResponse settleBaratBlocking(SettleBaratRequest request) {
        return settleBarat(request).block();
    }

    public Integer nonComplianceBaratBlocking(NonComplianceBaratRequest request) {
        return nonComplianceBarat(request).block();
    }

    private String serializeRequest(Object request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (Exception ex) {
            return String.valueOf(request);
        }
    }

    private Map<String, String> prepareHeaders(String accessToken, String digest, String signature) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("Digest", digest);
        headers.put("Content-Type", MediaType.APPLICATION_JSON_VALUE);
        headers.put("Signature", signature);
        return headers;
    }

    private Map<String, String> prepareHeadersEgh(String accessToken, String terminal, String clientInfo) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("terminalId", terminal);
        headers.put("Content-Type", MediaType.APPLICATION_JSON_VALUE);
        headers.put("clientInfo", clientInfo);
        return headers;
    }

    private Map<String, String> prepareHeaders(String accessToken) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("Content-Type", MediaType.APPLICATION_JSON_VALUE);
        return headers;
    }
}