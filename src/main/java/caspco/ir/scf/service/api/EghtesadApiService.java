package caspco.ir.scf.service.api;

import caspco.ir.scf.config.EghtesadodaraiProperties;
import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.service.schedule.OAuth2TokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

import static caspco.ir.scf.exception.ErrorCode.*;
import static caspco.ir.scf.exception.ExceptionLog.fmt;


@Slf4j
@Service
@RequiredArgsConstructor
public class EghtesadApiService {

    private final ExternalApiCallService externalApiCallService;
    private final OAuth2TokenService oAuth2TokenService;
    private final EghtesadodaraiProperties eghtesadodaraiProperties;
    private final ObjectMapper objectMapper;


    public Mono<PaymentNumberResponse> getPaymentNumber(
            PaymentNumberRequest request) {
        try {
            String endpoint = "/sitad-baratSepam/1.0/paymentNumber";
            String url = eghtesadodaraiProperties.getBaseUrl() + endpoint;

            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("EghtesadApiService getPaymentNumber OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeaders(eghtesadodaraiProperties.getDefaultTerminalId(),
                    eghtesadodaraiProperties.getDefaultClientInfo(), eghtesadodaraiProperties.getEfaultToken(),
                    eghtesadodaraiProperties.getDefaultPid(), accessToken);

            log.error("EghtesadApiService: Calling paymentNumber IssuerNN: {} OwnerNN {}  request [{}] ",
                    request.getIssuerNN(), request.getOwnerNN(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("EghtesadApiService: paymentNumber IssuerNN {} Httpcode: {} : apiResponse Body [{}]",
                                request.getIssuerNN(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, PaymentNumberResponse.class);
                        } else {
                            throw new BaseException(PAYMENT_NUMBER_API_ERROR.getMessage(),
                                    PAYMENT_NUMBER_API_ERROR.getCode(),
                                    fmt("getPaymentNumber httpCode=%s issuerNN=%s ownerNN=%s",
                                            apiResponse.getHttpcode(), request.getIssuerNN(), request.getOwnerNN()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("EghtesadApiService: paymentNumber  successful IssuerNN: {} ",
                                request.getIssuerNN());
                    })
                    .doOnError(error -> log.error("EghtesadApiService: paymentNumber IssuerNN {} request [{}] error Error: {}",
                            request.getIssuerNN(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("EghtesadApiService: Error preparing paymentNumber request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public PaymentNumberResponse getPaymentNumberBlocking(PaymentNumberRequest request) {
        return getPaymentNumber(request).block();
    }


    public Mono<PublishSepamResponse> publishSepamRequest(PublishSepamRequest request) {
        try {
            String endpoint = "/sitad-baratSepam/1.0/publishSepamRequest";
            String url = eghtesadodaraiProperties.getBaseUrl() + endpoint;

            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("EghtesadApiService publishSepamRequest OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeaders(eghtesadodaraiProperties.getDefaultTerminalId(),
                    eghtesadodaraiProperties.getDefaultClientInfo(), eghtesadodaraiProperties.getEfaultToken(),
                    eghtesadodaraiProperties.getDefaultPid(), accessToken);

            log.error("EghtesadApiService: Calling publishSepamRequest requestId: {} PaymentId {}  request [{}] ",
                    request.getRequestId(), request.getPaymentId(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("EghtesadApiService: publishSepamRequest requestId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getRequestId(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, PublishSepamResponse.class);
                        } else {
                            throw new BaseException(SEPAM_REQUEST_API_ERROR.getMessage(),
                                    SEPAM_REQUEST_API_ERROR.getCode(),
                                    fmt("publishSepamRequest httpCode=%s requestId=%s paymentId=%s",
                                            apiResponse.getHttpcode(), request.getRequestId(), request.getPaymentId()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("EghtesadApiService: publishSepamRequest  successful requestId: {} ",
                                request.getRequestId());
                    })
                    .doOnError(error -> log.error("EghtesadApiService: publishSepamRequest requestId {} request [{}] error Error: {}",
                            request.getRequestId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("EghtesadApiService: Error preparing publishSepamRequest request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public PublishSepamResponse getpublishSepamRequest(PublishSepamRequest request) {
        return publishSepamRequest(request).block();
    }


    public Mono<PublishSepamFinalizeResponse> publishSepamFinalize(PublishSepamFinalizeRequest request) {
        try {
            String endpoint = "/sitad-baratSepam/1.0/publishSepamFinalize";
            String url = eghtesadodaraiProperties.getBaseUrl() + endpoint;

            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("EghtesadApiService publishSepamFinalize OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeaders(eghtesadodaraiProperties.getDefaultTerminalId(),
                    eghtesadodaraiProperties.getDefaultClientInfo(), eghtesadodaraiProperties.getEfaultToken(),
                    eghtesadodaraiProperties.getDefaultPid(), accessToken);

            log.error("EghtesadApiService: Calling publishSepamFinalize requestId: {} PaymentId {}  request [{}] ",
                    request.getRequestId(), request.getRequestId(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("EghtesadApiService: publishSepamFinalize requestId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getRequestId(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, PublishSepamFinalizeResponse.class);
                        } else {
                            throw new BaseException(SEPAM_FINALIZE_API_ERROR.getMessage(),
                                    SEPAM_FINALIZE_API_ERROR.getCode(),
                                    fmt("publishSepamFinalize httpCode=%s requestId=%s",
                                            apiResponse.getHttpcode(), request.getRequestId()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("EghtesadApiService: publishSepamFinalize  successful requestId: {} ",
                                request.getRequestId());
                    })
                    .doOnError(error -> log.error("EghtesadApiService: publishSepamFinalize requestId {} request [{}] error Error: {}",
                            request.getRequestId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("EghtesadApiService: Error preparing publishSepamFinalize request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public PublishSepamFinalizeResponse getpublishSepamFinalize(PublishSepamFinalizeRequest request) {
        return publishSepamFinalize(request).block();
    }

    public Mono<PublishRequestInquiryResponse> publishRequestInquiry(PublishRequestInquiryRequest request) {
        try {
            String endpoint = "/sitad-baratSepam/1.0/publishRequestInquiry";
            String url = eghtesadodaraiProperties.getBaseUrl() + endpoint;

            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("EghtesadApiService publishRequestInquiry OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeaders(eghtesadodaraiProperties.getDefaultTerminalId(),
                    eghtesadodaraiProperties.getDefaultClientInfo(), eghtesadodaraiProperties.getEfaultToken(),
                    eghtesadodaraiProperties.getDefaultPid(), accessToken);

            log.error("EghtesadApiService: Calling publishRequestInquiry requestId: {} PaymentId {}  request [{}] ",
                    request.getRequestId(), request.getRequestId(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("EghtesadApiService: publishRequestInquiry requestId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getRequestId(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, PublishRequestInquiryResponse.class);
                        } else {
                            throw new BaseException(SEPAM_FINALIZE_API_ERROR.getMessage(),
                                    SEPAM_FINALIZE_API_ERROR.getCode(),
                                    fmt("publishRequestInquiry httpCode=%s requestId=%s",
                                            apiResponse.getHttpcode(), request.getRequestId()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("EghtesadApiService: publishRequestInquiry  successful requestId: {} ",
                                request.getRequestId());
                    })
                    .doOnError(error -> log.error("EghtesadApiService: publishRequestInquiry requestId {} request [{}] error Error: {}",
                            request.getRequestId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("EghtesadApiService: Error preparing publishRequestInquiry request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public PublishRequestInquiryResponse getpublishRequestInquiry(PublishRequestInquiryRequest request) {
        return publishRequestInquiry(request).block();
    }

    public Mono<DocumentFetchResponse> documentFetch(DocumentFetchRequest request) {
        try {
            String endpoint = "/sitad-baratSepam/1.0/documentFetch";
            String url = eghtesadodaraiProperties.getBaseUrl() + endpoint;

            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("EghtesadApiService documentFetch OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeaders(eghtesadodaraiProperties.getDefaultTerminalId(),
                    eghtesadodaraiProperties.getDefaultClientInfo(), eghtesadodaraiProperties.getEfaultToken(),
                    eghtesadodaraiProperties.getDefaultPid(), accessToken);

            log.error("EghtesadApiService: Calling documentFetch nationalNumber: {} draftId {}  request [{}] ",
                    request.getNationalNumber(), request.getDraftId(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("EghtesadApiService: documentFetch nationalNumber: {} draftId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getNationalNumber(), request.getDraftId(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, DocumentFetchResponse.class);
                        } else {
                            throw new BaseException(SEPAM_DOCUMENT_FETCH_API_ERROR.getMessage(),
                                    SEPAM_DOCUMENT_FETCH_API_ERROR.getCode(),
                                    fmt("documentFetch httpCode=%s nationalNumber=%s draftId=%s",
                                            apiResponse.getHttpcode(), request.getNationalNumber(), request.getDraftId()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("EghtesadApiService: documentFetch  successful nationalNumber: {} draftId {}  ",
                                request.getNationalNumber(), request.getDraftId());
                    })
                    .doOnError(error -> log.error("EghtesadApiService: documentFetch nationalNumber: {} draftId {} request [{}] error Error: {}",
                            request.getNationalNumber(), request.getDraftId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("EghtesadApiService: Error preparing documentFetch request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public DocumentFetchResponse getdocumentFetch(DocumentFetchRequest request) {
        return documentFetch(request).block();
    }

    public Mono<PublishRequestCancelResponse> publishRequestCancel(PublishRequestCancelRequest request) {
        try {
            String endpoint = "/sitad-baratSepam/1.0/publishRequestCancel";
            String url = eghtesadodaraiProperties.getBaseUrl() + endpoint;

            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("EghtesadApiService publishRequestCancel OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeaders(eghtesadodaraiProperties.getDefaultTerminalId(),
                    eghtesadodaraiProperties.getDefaultClientInfo(), eghtesadodaraiProperties.getEfaultToken(),
                    eghtesadodaraiProperties.getDefaultPid(), accessToken);

            log.error("EghtesadApiService: Calling publishRequestCancel nationalNumber: {} draftId {}  request [{}] ",
                    request.getNationalNumber(), request.getRequestId(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("EghtesadApiService: publishRequestCancel nationalNumber: {} requestId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getNationalNumber(), request.getRequestId(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, PublishRequestCancelResponse.class);
                        } else {
                            throw new BaseException(SEPAM_DOCUMENT_FETCH_API_ERROR.getMessage(),
                                    SEPAM_DOCUMENT_FETCH_API_ERROR.getCode(),
                                    fmt("publishRequestCancel httpCode=%s nationalNumber=%s requestId=%s",
                                            apiResponse.getHttpcode(), request.getNationalNumber(), request.getRequestId()));
                        }
                    })
                    .doOnError(error -> log.error("EghtesadApiService: publishRequestCancel nationalNumber: {} requestId {} request [{}] error Error: {}",
                            request.getNationalNumber(), request.getRequestId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("EghtesadApiService: Error preparing publishRequestCancel request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public PublishRequestCancelResponse getpublishRequestCancel(PublishRequestCancelRequest request) {
        return publishRequestCancel(request).block();
    }


    public Mono<EndorsementResponse> endorsementRequest(EndorsementRequest request) {
        try {
            String endpoint = "/sitad-baratSepamV3/1.0/endorsementRequest";
            String url = eghtesadodaraiProperties.getBaseUrl() + endpoint;

            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("EghtesadApiService endorsementRequest OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeaders(eghtesadodaraiProperties.getDefaultTerminalId(),
                    eghtesadodaraiProperties.getDefaultClientInfo(), eghtesadodaraiProperties.getEfaultToken(),
                    eghtesadodaraiProperties.getDefaultPid(), accessToken);

            log.error("EghtesadApiService: Calling endorsementRequest OwnerNN: {} draftId {} request [{}]",
                    request.getOwnerNN(), request.getDraftId(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("EghtesadApiService: endorsementRequest OwnerNN: {} draftId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getOwnerNN(), request.getDraftId(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, EndorsementResponse.class);
                        } else {
                            throw new BaseException(SEPAM_DOCUMENT_FETCH_API_ERROR.getMessage(),
                                    SEPAM_DOCUMENT_FETCH_API_ERROR.getCode(),
                                    fmt("endorsementRequest httpCode=%s OwnerNN=%s draftId=%s",
                                            apiResponse.getHttpcode(), request.getOwnerNN(), request.getDraftId()));
                        }
                    })
                    .doOnError(error -> log.error("EghtesadApiService: endorsementRequest OwnerNN: {} draftId {} request [{}] error Error: {}",
                            request.getOwnerNN(), request.getDraftId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("EghtesadApiService: Error preparing endorsementRequest request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public EndorsementResponse getEndorsementRequest(EndorsementRequest request) {
        return endorsementRequest(request).block();
    }

    public Mono<RequestInfoResponse> requestInfo(RequestInfoRequest request) {
        try {
            String endpoint = "/sitad-baratSepam/1.0/requestInfo";
            String url = eghtesadodaraiProperties.getBaseUrl() + endpoint;

            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("EghtesadApiService requestInfo OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeaders(eghtesadodaraiProperties.getDefaultTerminalId(),
                    eghtesadodaraiProperties.getDefaultClientInfo(), eghtesadodaraiProperties.getEfaultToken(),
                    eghtesadodaraiProperties.getDefaultPid(), accessToken);

            log.error("EghtesadApiService: Calling requestInfo draftId: {}  request [{}]",
                    request.getDraftId(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("EghtesadApiService: requestInfo  draftId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getDraftId(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, RequestInfoResponse.class);
                        } else {
                            throw new BaseException(SEPAM_DOCUMENT_FETCH_API_ERROR.getMessage(),
                                    SEPAM_DOCUMENT_FETCH_API_ERROR.getCode(),
                                    fmt("requestInfo httpCode=%s draftId=%s",
                                            apiResponse.getHttpcode(), request.getDraftId()));
                        }
                    })
                    .doOnError(error -> log.error("EghtesadApiService: requestInfo draftId {} request [{}] error Error: {}",
                            request.getDraftId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("EghtesadApiService: Error preparing requestInfo request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public RequestInfoResponse getRequestInfo(RequestInfoRequest request) {
        return requestInfo(request).block();
    }


    public Mono<EndorsementFinalizeResponse> endorsementFinalize(EndorsementFinalizeRequest request) {
        try {
            String endpoint = "/sitad-baratSepamV3/1.0/endorsementFinalize";
            String url = eghtesadodaraiProperties.getBaseUrl() + endpoint;

            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("EghtesadApiService endorsementFinalize OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeadersEghtesad(eghtesadodaraiProperties.getDefaultTerminalId(),
                    eghtesadodaraiProperties.getDefaultClientInfo(), eghtesadodaraiProperties.getEfaultToken(),
                    eghtesadodaraiProperties.getDefaultPid(), accessToken);

            log.error("EghtesadApiService: Calling endorsementFinalize requestId: {} request [{}]",
                    request.getRequestId(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("EghtesadApiService: endorsementFinalize  requestId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getRequestId(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, EndorsementFinalizeResponse.class);
                        } else {
                            throw new BaseException(SEPAM_DOCUMENT_FETCH_API_ERROR.getMessage(),
                                    SEPAM_DOCUMENT_FETCH_API_ERROR.getCode(),
                                    fmt("endorsementFinalize httpCode=%s requestId=%s",
                                            apiResponse.getHttpcode(), request.getRequestId()));
                        }
                    })
                    .doOnError(error -> log.error("EghtesadApiService: endorsementFinalize requestId {} request [{}] error Error: {}",
                            request.getRequestId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("EghtesadApiService: Error preparing endorsementFinalize request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public EndorsementFinalizeResponse getEndorsementFinalize(EndorsementFinalizeRequest request) {
        return endorsementFinalize(request).block();
    }


    public Mono<PublishMyRequestsResponse> publishMyRequests(PublishMyRequestsRequest request) {
        try {
            String endpoint = "/sitad-baratSepam/1.0/publishMyRequests";
            String url = eghtesadodaraiProperties.getBaseUrl() + endpoint;

            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("EghtesadApiService publishMyRequests OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeaders(eghtesadodaraiProperties.getDefaultTerminalId(),
                    eghtesadodaraiProperties.getDefaultClientInfo(), eghtesadodaraiProperties.getEfaultToken(),
                    eghtesadodaraiProperties.getDefaultPid(), accessToken);

            log.error("EghtesadApiService: Calling publishMyRequests NationalNumber: {} request [{}] ",
                    request.getNationalNumber(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("EghtesadApiService: publishMyRequests NationalNumber {} Httpcode: {} : apiResponse Body [{}]",
                                request.getNationalNumber(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, PublishMyRequestsResponse.class);
                        } else {
                            throw new BaseException(SEPAM_FINALIZE_API_ERROR.getMessage(),
                                    SEPAM_FINALIZE_API_ERROR.getCode(),
                                    fmt("publishMyRequests httpCode=%s NationalNumber=%s",
                                            apiResponse.getHttpcode(), request.getNationalNumber()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("EghtesadApiService: publishMyRequests  successful NationalNumber: {} ",
                                request.getNationalNumber());
                    })
                    .doOnError(error -> log.error("EghtesadApiService: publishMyRequests NationalNumber {} request [{}] error Error: {}",
                            request.getNationalNumber(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("EghtesadApiService: Error preparing publishMyRequests request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public PublishMyRequestsResponse getpublishMyRequests(PublishMyRequestsRequest request) {
        return publishMyRequests(request).block();
    }












    public Mono<SettlementRequestResponse> settlementRequest(SettlementRequestRequest request) {
        try {
            String endpoint = "/sitad-baratSepamV3/1.0/settlementRequest";
            String url = eghtesadodaraiProperties.getBaseUrl() + endpoint;

            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("EghtesadApiService settlementRequest OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeaders(eghtesadodaraiProperties.getDefaultTerminalId(),
                    eghtesadodaraiProperties.getDefaultClientInfo(), eghtesadodaraiProperties.getEfaultToken(),
                    eghtesadodaraiProperties.getDefaultPid(), accessToken);

            log.error("EghtesadApiService: Calling settlementRequest ownerNN: {} request [{}] ",
                    request.getOwnerNN(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("EghtesadApiService: settlementRequest ownerNN {} Httpcode: {} : apiResponse Body [{}]",
                                request.getOwnerNN(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, SettlementRequestResponse.class);
                        } else {
                            throw new BaseException(SEPAM_FINALIZE_API_ERROR.getMessage(),
                                    SEPAM_FINALIZE_API_ERROR.getCode(),
                                    fmt("settlementRequest httpCode=%s ownerNN=%s",
                                            apiResponse.getHttpcode(), request.getOwnerNN()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("EghtesadApiService: settlementRequest  successful ownerNN: {} ",
                                request.getOwnerNN());
                    })
                    .doOnError(error -> log.error("EghtesadApiService: settlementRequest ownerNN {} request [{}] error Error: {}",
                            request.getOwnerNN(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("EghtesadApiService: Error preparing settlementRequest request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public SettlementRequestResponse settlementRequestBlocking(SettlementRequestRequest request) {
        return settlementRequest(request).block();
    }






    public Mono<SettlementFinalizeResponse> settlementFinalize(SettlementFinalizeRequest request) {
        try {
            String endpoint = "/sitad-baratSepamV3/1.0/settlementFinalize";
            String url = eghtesadodaraiProperties.getBaseUrl() + endpoint;

            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("EghtesadApiService settlementFinalize OAuth2 token is not available"));
            }

            // Prepare headers
            Map<String, String> headers = prepareHeaders(eghtesadodaraiProperties.getDefaultTerminalId(),
                    eghtesadodaraiProperties.getDefaultClientInfo(), eghtesadodaraiProperties.getEfaultToken(),
                    eghtesadodaraiProperties.getDefaultPid(), accessToken);

            log.error("EghtesadApiService: Calling settlementFinalize requestId: {} request [{}] ",
                    request.getRequestId(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("EghtesadApiService: settlementFinalize requestId {} Httpcode: {} : apiResponse Body [{}]",
                                request.getRequestId(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, SettlementFinalizeResponse.class);
                        } else {
                            throw new BaseException(SEPAM_FINALIZE_API_ERROR.getMessage(),
                                    SEPAM_FINALIZE_API_ERROR.getCode(),
                                    fmt("settlementFinalize httpCode=%s requestId=%s",
                                            apiResponse.getHttpcode(), request.getRequestId()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("EghtesadApiService: settlementFinalize  successful requestId: {} ",
                                request.getRequestId());
                    })
                    .doOnError(error -> log.error("EghtesadApiService: settlementFinalize requestId {} request [{}] error Error: {}",
                            request.getRequestId(), serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("EghtesadApiService: Error preparing settlementFinalize request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public SettlementFinalizeResponse settlementFinalizeBlocking(SettlementFinalizeRequest request) {
        return settlementFinalize(request).block();
    }





    private String serializeRequest(Object request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (Exception ex) {
            return String.valueOf(request);
        }
    }

    private Map<String, String> prepareHeadersEghtesad(String terminalId, String clientInfo,
                                                       String token, String pid, String accessToken) {


        // Prepare headers
        Map<String, String> headers = new HashMap<>();
        headers.put("terminalId", terminalId);
        headers.put("clientInfo", clientInfo);
        headers.put("token", "eyJhbGciOiJSUzI1NiIsInR5cCIgOiAiSldUIiwia2lkIiA6ICJNQnQ5M1pfOVg3eUtJbjREZVRKaEcyVnFPWVB2ekY2U3J2N01TU0RlU2djIn0.eyJleHAiOjE3Nzg2NjI1NTQsImlhdCI6MTc3ODU3NjE1NCwianRpIjoiMjBlYWVjNGItMTZhNC00MzhkLWEzZDQtOWRkNjYyNjY1MGQ0IiwiaXNzIjoiaHR0cDovLzE5Mi4xNjguMTY2LjY6NTAwMC9hdXRoL3JlYWxtcy9SZWFsbS1Qcm9taXNzb3J5LURyYWZ0IiwiYXVkIjoiYWNjb3VudCIsInN1YiI6IjA1MTRhMDY2LTA0NjgtNGRmZS1iZGIxLTZmZDY5NzI5OGJlMCIsInR5cCI6IkJlYXJlciIsImF6cCI6ImNsaWVudC1wYXJzaWFuIiwiYWNyIjoiMSIsInJlYWxtX2FjY2VzcyI6eyJyb2xlcyI6WyJvZmZsaW5lX2FjY2VzcyIsImRlZmF1bHQtcm9sZXMtcmVhbG0tcHJvbWlzc29yeS1kcmFmdCIsInVtYV9hdXRob3JpemF0aW9uIl19LCJyZXNvdXJjZV9hY2Nlc3MiOnsiYWNjb3VudCI6eyJyb2xlcyI6WyJtYW5hZ2UtYWNjb3VudCIsIm1hbmFnZS1hY2NvdW50LWxpbmtzIiwidmlldy1wcm9maWxlIl19fSwic2NvcGUiOiJlbWFpbCBwcm9maWxlIiwiZW1haWxfdmVyaWZpZWQiOmZhbHNlLCJjbGllbnRIb3N0IjoiMTkyLjE2OC4xNjYuMjUiLCJjbGllbnRJZCI6ImNsaWVudC1wYXJzaWFuIiwicHJlZmVycmVkX3VzZXJuYW1lIjoic2VydmljZS1hY2NvdW50LWNsaWVudC1wYXJzaWFuIiwidGVybWluYWxJZCI6IjY4NSIsImNsaWVudEFkZHJlc3MiOiIxOTIuMTY4LjE2Ni4yNSJ9.V8m7bWkrS9E0_z74oG7LNMshNLizUfHj6Kb46O_oTAGkx0fx9ZuPCFB8s3y70hBrbgEJ0pDMv_hyGNLmrIQnMueWDUxZOWLgqSrvfWhfHxCVsN0xuJpXG0D3-QK6EA89RG7yg6Bs19HkQt9t9DH9bfuatZRAlnlMYsJ737pxgJ9478T7aX7i2Np6RsyhhkrXtAhRaUfRVJG6bE9Q0I_OGoHPHDP97kzVARZCK_XF0yPu-Rx38pzxKM-nmA6aMHqn3KqvkI-s-WKzujv2h7AF-yzDwvF8HUibbX5gvs3y2_mzF0-TNu3rC0KpEOKye7euGXBrcuJ3g1ehPz60F1aQJA");
        headers.put("pid", "6995715cadcc04718793ec92");
        headers.put("Authorization", "Bearer 4bea566c-b614-4411-ba37-16797a3bb54e");
        headers.put("Content-Type", MediaType.APPLICATION_JSON_VALUE);

        return headers;
    }

    private Map<String, String> prepareHeaders(String terminalId, String clientInfo, String token, String pid, String accessToken) {


        // Prepare headers
        Map<String, String> headers = new HashMap<>();
        headers.put("terminalId", terminalId);
        headers.put("clientInfo", clientInfo);
        headers.put("token", token);
//            headers.put("pid", pid);
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("Content-Type", MediaType.APPLICATION_JSON_VALUE);

        return headers;
    }


}

