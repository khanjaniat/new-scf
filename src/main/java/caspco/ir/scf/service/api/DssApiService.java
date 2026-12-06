package caspco.ir.scf.service.api;

import caspco.ir.scf.config.DssProperties;
import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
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
public class DssApiService {

    private final ExternalApiCallService externalApiCallService;
    private final DssProperties dssProperties;

    private final ObjectMapper objectMapper;


    public Mono<DssPdfSignResponse> dssPdfSign(
            DssPdfSignRequest request) {
        try {
            String endpoint = "/api/DSService/PDFSign";
            String url = dssProperties.getBaseUrl() + endpoint;

            request.setDsProfile(dssProperties.getProfile());

            // Prepare headers
            Map<String, String> headers = prepareHeaders();

            log.error("DssApiService: Calling PDFSign  url [{}]", url);


            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
//                        log.error("DssApiService: PDFSign Httpcode: {} apiResponse Body [{}]",
//                                apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, DssPdfSignResponse.class);
                        } else {
                            throw new BaseException(DSS_BANK_SIGN_API_ERROR.getMessage(),
                                    DSS_BANK_SIGN_API_ERROR.getCode(),
                                    fmt("dssPdfSign httpCode=%s", apiResponse.getHttpcode()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("DssApiService: PDFSign  successful  ");
                    })
                    .doOnError(error -> log.error("DssApiService: PDFSign request [{}] error Error: {}",
                            serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("DssApiService: Error preparing PDFSign Error: {}",
                    e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public DssPdfSignResponse getDssPdfSignBlocking(DssPdfSignRequest request) {
        return dssPdfSign(request).block();
    }


    public Mono<ValidateCertificateEntirelyExResponse> validateCertificateEntirelyEx(ValidateCertificateEntirelyExRequest request) {
        try {
            String endpoint = "/api/VAService/ValidateCertificateEntirelyEx";
            String url = dssProperties.getBaseUrl() + endpoint;


            // Prepare headers
            Map<String, String> headers = prepareHeaders();

            log.error("DssApiService: Calling validateCertificateEntirelyEx  url [{}] request [{}]",
                    url, serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("DssApiService: validateCertificateEntirelyEx Httpcode: {} apiResponse Body [{}]",
                                apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, ValidateCertificateEntirelyExResponse.class);
                        } else {
                            throw new BaseException(DSS_CERT_VALIDATIN_API_ERROR.getMessage(),
                                    DSS_CERT_VALIDATIN_API_ERROR.getCode(),
                                    fmt("validateCertificateEntirelyEx httpCode=%s", apiResponse.getHttpcode()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("DssApiService: validateCertificateEntirelyEx  successful  ");
                    })
                    .doOnError(error -> log.error("DssApiService: validateCertificateEntirelyEx request [{}] error Error: {}",
                            serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("DssApiService: Error preparing validateCertificateEntirelyEx request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public ValidateCertificateEntirelyExResponse getValidateCertificateEntirelyExBlocking(ValidateCertificateEntirelyExRequest request) {
        return validateCertificateEntirelyEx(request).block();
    }


    public Mono<PdfDigestForMultiSignResponse> pdfDigestForMultiSign(PdfDigestForMultiSignRequest request) {


        String endpoint = "/api/CryptoService/PDFDigestForMultiSign";
        String url = dssProperties.getBaseUrl() + endpoint;

        log.error("DssApiService: Calling pdfDigestForMultiSign  url [{}] request [{}]",
                url, serializeRequest(request));
        try {


            // Prepare headers
            Map<String, String> headers = prepareHeaders();


            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("DssApiService: pdfDigestForMultiSign Httpcode: {} apiResponse Body [{}]",
                                apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, PdfDigestForMultiSignResponse.class);
                        } else {
                            throw new BaseException(DSS_PUT_SIGN_TO_FILE_API_ERROR.getMessage(),
                                    DSS_PUT_SIGN_TO_FILE_API_ERROR.getCode(),
                                    fmt("pdfDigestForMultiSign httpCode=%s", apiResponse.getHttpcode()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("DssApiService: pdfDigestForMultiSign  successful  ");
                    })
                    .doOnError(error -> log.error("DssApiService: pdfDigestForMultiSign error Error: {}",
                            error.getMessage(), error));

        } catch (Exception e) {
            log.error("DssApiService: Error preparing pdfDigestForMultiSign  Error: {}"
                    , e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public PdfDigestForMultiSignResponse getPdfDigestForMultiSignBlocking(PdfDigestForMultiSignRequest request) {
        return pdfDigestForMultiSign(request).block();
    }


    public Mono<PutPDFSignatureForMultiSignResponse> putPDFSignatureForMultiSign(PutPDFSignatureForMultiSignRequest request) {
        try {
            String endpoint = "/api/CryptoService/PutPDFSignatureForMultiSign";
            String url = dssProperties.getBaseUrl() + endpoint;


            // Prepare headers
            Map<String, String> headers = prepareHeaders();

            log.error("DssApiService: Calling PutPDFSignatureForMultiSign url [{}] request [{}]", url, serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("DssApiService: PutPDFSignatureForMultiSign Httpcode: {} apiResponse Body [{}]",
                                apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, PutPDFSignatureForMultiSignResponse.class);
                        } else {
                            throw new BaseException(DSS_CERT_FILE_VALIDATION_API_ERROR.getMessage(),
                                    DSS_CERT_FILE_VALIDATION_API_ERROR.getCode(),
                                    fmt("PutPDFSignatureForMultiSign httpCode=%s", apiResponse.getHttpcode()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("DssApiService: PutPDFSignatureForMultiSign  successful  ");
                    })
                    .doOnError(error -> log.error("DssApiService: PutPDFSignatureForMultiSign  error Error: {}"
                            , error.getMessage(), error));

        } catch (Exception e) {
            log.error("DssApiService: Error preparing PutPDFSignatureForMultiSign  Error: {}",
                    e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public PutPDFSignatureForMultiSignResponse getputPDFSignatureForMultiSignBlocking(PutPDFSignatureForMultiSignRequest request) {
        return putPDFSignatureForMultiSign(request).block();
    }


    public Mono<PdfVerifyAndValidateCertificateResponse> pdfVerifyAndValidateCertificate(PdfVerifyAndValidateCertificateRequest request) {
        try {
            String endpoint = "/api/CryptoService/PDFVerifyAndValidateCertificate";
            String url = dssProperties.getBaseUrl() + endpoint;


            // Prepare headers
            Map<String, String> headers = prepareHeaders();

            log.error("DssApiService: Calling PDFVerifyAndValidateCertificate url  [{}] request [{}]",
                    url,serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        log.error("DssApiService: PDFVerifyAndValidateCertificate Httpcode: {} apiResponse Body [{}]",
                                apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == 200) {
                            return externalApiCallService.castToDto(apiResponse, PdfVerifyAndValidateCertificateResponse.class);
                        } else {
                            throw new BaseException(DSS_CERT_FILE_VALIDATION_API_ERROR.getMessage(),
                                    DSS_CERT_FILE_VALIDATION_API_ERROR.getCode(),
                                    fmt("pdfVerifyAndValidateCertificate httpCode=%s", apiResponse.getHttpcode()));
                        }
                    })
                    .doOnSuccess(response -> {

                        log.info("DssApiService: PDFVerifyAndValidateCertificate  successful  ");
                    })
                    .doOnError(error -> log.error("DssApiService: PDFVerifyAndValidateCertificate request [{}] error Error: {}",
                            serializeRequest(request), error.getMessage(), error));

        } catch (Exception e) {
            log.error("DssApiService: Error preparing PDFVerifyAndValidateCertificate request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }


    public PdfVerifyAndValidateCertificateResponse getPdfVerifyAndValidateCertificateBlocking(PdfVerifyAndValidateCertificateRequest request) {
        return pdfVerifyAndValidateCertificate(request).block();
    }


    private String serializeRequest(Object request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (Exception ex) {
            return String.valueOf(request);
        }
    }

    private Map<String, String> prepareHeaders() {


        Map<String, String> headers = new HashMap<>();

        headers.put("Content-Type", MediaType.APPLICATION_JSON_VALUE);

        return headers;
    }


}

