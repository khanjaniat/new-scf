package caspco.ir.scf.service.api;


import caspco.ir.scf.config.ParsianProperties;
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
public class ParsianApiService {

    private final ExternalApiCallService externalApiCallService;
    private final OAuth2TokenService oAuth2TokenService;
    private final ParsianProperties parsianProperties;
    private final ObjectMapper objectMapper;

    private Mono<ServiceIDMatchingResponse> validateShahkar(ServiceIDMatching request) {
        try {
            String endpoint = "/shahkar-gateway/1.0/serviceID-matching";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling validateShahkar CallReferenceId: {} request [{}]",
                    request.getIdentificationNo(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: validateShahkar successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, ServiceIDMatchingResponse.class);
                        } else {
                            log.error("ParsianService: validateShahkar failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new BaseException(SHAHKAR_API_ERROR.getMessage(), SHAHKAR_API_ERROR.getCode(),
                                    fmt("validateShahkar httpCode=%s identificationNo=%s",
                                            apiResponse.getHttpcode(), request.getIdentificationNo()));
                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: validateShahkar successful  CallReferenceId: {}",
                                    request.getIdentificationNo())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: validateShahkar error  CallReferenceId: {} request [{}] Error: {}",
                                    request.getIdentificationNo(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing validateShahkar request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public ServiceIDMatchingResponse getValidateShahkar(ServiceIDMatching request) {
        return validateShahkar(request).block();
    }


    private Mono<SendOtpResponse> otpGeneratorWithMobileNo(SendOtp request) {
        try {
            String endpoint = "/channelServices/1.0/otpGeneratorWithMobileNo";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling otpGeneratorWithMobileNo CallReferenceId: {} request [{}]",
                    request.getMobileNo(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: otpGeneratorWithMobileNo successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, SendOtpResponse.class);
                        } else {
                            log.error("ParsianService: otpGeneratorWithMobileNo failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new BaseException(SENDOTP_API_ERROR.getMessage(), SENDOTP_API_ERROR.getCode(),
                                    fmt("otpGeneratorWithMobileNo httpCode=%s mobileNo=%s",
                                            apiResponse.getHttpcode(), request.getMobileNo()));
                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: otpGeneratorWithMobileNo successful  CallReferenceId: {}",
                                    request.getMobileNo())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: otpGeneratorWithMobileNo error  CallReferenceId: {} request [{}] Error: {}",
                                    request.getMobileNo(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing otpGeneratorWithMobileNo request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public SendOtpResponse sendOtp(SendOtp request) {
        return otpGeneratorWithMobileNo(request).block();
    }


    private Mono<ValidateOtpResponse> validateMobileNoWithOtp(ValidateOtp request) {
        try {
            String endpoint = "/channelServices/1.0/validateMobileNoWithOtp";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling validateMobileNoWithOtp CallReferenceId: {} request [{}]",
                    request.getMobileNo(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: validateMobileNoWithOtp successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, ValidateOtpResponse.class);
                        } else {
                            log.error("ParsianService: validateMobileNoWithOtp failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new BaseException(VALIDATEOTP_API_ERROR.getMessage(), VALIDATEOTP_API_ERROR.getCode(),
                                    fmt("validateMobileNoWithOtp httpCode=%s mobileNo=%s",
                                            apiResponse.getHttpcode(), request.getMobileNo()));
                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: validateMobileNoWithOtp successful  CallReferenceId: {}",
                                    request.getMobileNo())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: validateMobileNoWithOtp error  CallReferenceId: {} request [{}] Error: {}",
                                    request.getMobileNo(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing validateMobileNoWithOtp request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public ValidateOtpResponse validatOtp(ValidateOtp request) {
        return validateMobileNoWithOtp(request).block();
    }


    private Mono<GetEstelam3TResponse> inquiryCivilRegistry(getEstelam3T request) {
        try {
            String endpoint = "/civil_registration/1.0/getEstelam3T";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling inquiryCivilRegistry CallReferenceId: {} request [{}]",
                    request.getInfo().getNin(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: inquiryCivilRegistry successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, GetEstelam3TResponse.class);
                        } else {
                            log.error("ParsianService: inquiryCivilRegistry failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new BaseException(VALIDATEOTP_API_ERROR.getMessage(), VALIDATEOTP_API_ERROR.getCode(),
                                    fmt("inquiryCivilRegistry httpCode=%s nin=%s",
                                            apiResponse.getHttpcode(), request.getInfo().getNin()));
                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: inquiryCivilRegistry successful  CallReferenceId: {}",
                                    request.getInfo().getNin())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: inquiryCivilRegistry error  CallReferenceId: {} request [{}] Error: {}",
                                    request.getInfo().getNin(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing inquiryCivilRegistry request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public GetEstelam3TResponse getInquiryCivilRegistry(getEstelam3T request) {
        return inquiryCivilRegistry(request).block();
    }


    private Mono<AddressStringByPostCodeResponse> inquiryPostCode(AddressStringByPostCode request) {
        try {
            String endpoint = "/post/1.0/addressStringByPostcode";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling inquiryPostCode CallReferenceId: {} request [{}]",
                    request.getPostcodes().get(0).getPostCode(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: inquiryPostCode successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, AddressStringByPostCodeResponse.class);
                        } else {
                            log.error("ParsianService: inquiryPostCode failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new BaseException(POST_API_ERROR.getMessage(), POST_API_ERROR.getCode(),
                                    fmt("inquiryPostCode httpCode=%s postCode=%s",
                                            apiResponse.getHttpcode(), request.getPostcodes().get(0).getPostCode()));
                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: inquiryPostCode successful  CallReferenceId: {}",
                                    request.getPostcodes().get(0).getPostCode())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: inquiryPostCode error  CallReferenceId: {} request [{}] Error: {}",
                                    request.getPostcodes().get(0).getPostCode(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing inquiryPostCode request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public AddressStringByPostCodeResponse getPostCode(AddressStringByPostCode request) {
        return inquiryPostCode(request).block();
    }


    private Mono<GetAllWithdrawalConditionCustomersResponse> allWithdrawalConditionCustomers(GetAllWithdrawalConditionCustomersRequest request) {
        try {
            String endpoint = "/barat/1.0/getAllWithdrawalConditionCustomers";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling GetAllWithdrawalConditionCustomersResponse CallReferenceId: {} request [{}]",
                    request.getExternalRef(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: GetAllWithdrawalConditionCustomersResponse successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, GetAllWithdrawalConditionCustomersResponse.class);
                        } else {
                            log.error("ParsianService: GetAllWithdrawalConditionCustomersResponse failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            if (apiResponse.getHttpcode() == 400) {
                                EbankingErrorResponseDTO ebankingErrorResponseDTO =
                                        externalApiCallService.castToDto(apiResponse, EbankingErrorResponseDTO.class);

                                throw new BaseException(ebankingErrorResponseDTO.getDescription().getFaIr(),
                                        GET_ALLWITHDRAWAL_CONDITION_CUSTOMERS_API_ERROR.getCode(),
                                        fmt("allWithdrawalConditionCustomers httpCode=400 externalRef=%s",
                                                request.getExternalRef()));

                            } else {

                                throw new BaseException(GET_ALLWITHDRAWAL_CONDITION_CUSTOMERS_API_ERROR.getMessage(),
                                        GET_ALLWITHDRAWAL_CONDITION_CUSTOMERS_API_ERROR.getCode(),
                                        fmt("allWithdrawalConditionCustomers httpCode=%s externalRef=%s",
                                                apiResponse.getHttpcode(), request.getExternalRef()));
                            }
                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: GetAllWithdrawalConditionCustomersResponse successful  CallReferenceId: {}",
                                    request.getExternalRef())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: GetAllWithdrawalConditionCustomersResponse error  CallReferenceId: {} request [{}] Error: {}",
                                    request.getExternalRef(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing GetAllWithdrawalConditionCustomersResponse request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public GetAllWithdrawalConditionCustomersResponse getAllWithdrawalConditionCustomers(GetAllWithdrawalConditionCustomersRequest request) {
        return allWithdrawalConditionCustomers(request).block();
    }

//
//    private Mono<SsoLoginResponse> ssoLogin(SsoLoginRequest request) {
//        try {
//            String endpoint = "/sso/1.0/ssologin";
//            String url = parsianProperties.getServiceurl() + endpoint;
//
//
//            // Get OAuth2 token
//            String accessToken = oAuth2TokenService.getAccessToken();
//            if (accessToken == null || accessToken.isEmpty()) {
//                return Mono.error(new RuntimeException("OAuth2 token is not available"));
//            }
//
//
//            // Prepare headers
//            Map<String, String> headers = prepareHeaders(accessToken);
//
//            log.error("ParsianService: Calling ssoLogin CallReferenceId: {} request [{}]", request.getToken(),
//                    serializeRequest(request));
//
//            // Make API call
//            return externalApiCallService.postWithHeaders(url, request, headers)
//                    .map(apiResponse -> {
//                        if (apiResponse.getHttpcode() == 200) {
//                            log.error("ParsianService: ssoLogin successful  HttpStatus [{}]  Response Body [{}]",
//                                    apiResponse.getHttpcode(), apiResponse.getBody());
//
//                            return externalApiCallService.castToDto(apiResponse, SsoLoginResponse.class);
//                        } else {
//                            log.error("ParsianService: ssoLogin failed  HttpStatus [{}]  Response Body [{}]",
//                                    apiResponse.getHttpcode(), apiResponse.getBody());
//                            throw new BaseException(SHAHKAR_API_ERROR.getMessage(), SHAHKAR_API_ERROR.getCode(),
//                                    fmt("ssoLogin httpCode=%s token=%s",
//                                            apiResponse.getHttpcode(), request.getToken()));
//                        }
//                    })
//                    .doOnSuccess(
//                            response -> log.info("ParsianService: ssoLogin successful  CallReferenceId: {}",
//                                    request.getToken())
//                    )
//                    .doOnError(
//                            error -> log.error("ParsianService: ssoLogin error  CallReferenceId: {} request [{}] Error: {}",
//                                    request.getToken(), serializeRequest(request), error.getMessage(), error)
//                    );
//
//        } catch (Exception e) {
//            log.error("ParsianService: Error preparing ssoLogin request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
//            return Mono.error(e);
//        }
//    }
//
//    public SsoLoginResponse getSsoLogin(SsoLoginRequest request) {
//        return ssoLogin(request).block();
//    }


    private Mono<GetCustomerInfoResponseDTO> customerInfo(CifDTO request) {
        try {
            String endpoint = "/channelServices/1.0/getCustomerInfo";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling customerInfo CallReferenceId: {} request [{}]",
                    request.getCif(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: customerInfo successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, GetCustomerInfoResponseDTO.class);
                        } else {
                            if (apiResponse.getHttpcode() == 400) {

                                EbankingErrorResponseDTO ebankingErrorResponseDTO =
                                        externalApiCallService.castToDto(apiResponse, EbankingErrorResponseDTO.class);

                                throw new BaseException(ebankingErrorResponseDTO.getDescription().getFaIr(),
                                        GET_Cif_API_ERROR.getCode(),
                                        fmt("customerInfo httpCode=400 cif=%s", request.getCif()));

                            } else {
                                log.error("ParsianService: customerInfo failed  HttpStatus [{}]  Response Body [{}]",
                                        apiResponse.getHttpcode(), apiResponse.getBody());

                                throw new BaseException(GET_Cif_API_ERROR.getMessage(),
                                        GET_Cif_API_ERROR.getCode(),
                                        fmt("customerInfo httpCode=%s cif=%s",
                                                apiResponse.getHttpcode(), request.getCif()));
                            }

                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: customerInfo successful  CallReferenceId: {}",
                                    request.getCif())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: customerInfo error  CallReferenceId: {} request [{}] Error: {}",
                                    request.getCif(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing customerInfo request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public GetCustomerInfoResponseDTO getCustomerInfo(CifDTO request) {
        return customerInfo(request).block();
    }


    private Mono<EstelamAsliResponseDTO> getEstelamAsli(EstelamAsliResquestDTO request) {
        try {
            String endpoint = "/channelServices/1.0/getEstelamAsli";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling getEstelamAsli CallReferenceId: {} request [{}]",
                    request.getCstmrShenase(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: getEstelamAsli successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, EstelamAsliResponseDTO.class);
                        } else {
                            if (apiResponse.getHttpcode() == 400) {

                                EbankingErrorResponseDTO ebankingErrorResponseDTO =
                                        externalApiCallService.castToDto(apiResponse, EbankingErrorResponseDTO.class);

                                throw new BaseException(ebankingErrorResponseDTO.getDescription().getFaIr(),
                                        SAMAT_INQUYIY_API_ERROR.getCode(),
                                        fmt("getEstelamAsli httpCode=400 cstmrShenase=%s", request.getCstmrShenase()));

                            } else {
                                log.error("ParsianService: getEstelamAsli failed  HttpStatus [{}]  Response Body [{}]",
                                        apiResponse.getHttpcode(), apiResponse.getBody());

                                throw new BaseException(SAMAT_INQUYIY_API_ERROR.getMessage(),
                                        SAMAT_INQUYIY_API_ERROR.getCode(),
                                        fmt("getEstelamAsli httpCode=%s cstmrShenase=%s",
                                                apiResponse.getHttpcode(), request.getCstmrShenase()));
                            }

                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: getEstelamAsli successful  CallReferenceId: {}",
                                    request.getCstmrShenase())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: getEstelamAsli error  CallReferenceId: {} request [{}] Error: {}",
                                    request.getCstmrShenase(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing getEstelamAsli request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public EstelamAsliResponseDTO estelamAsli(EstelamAsliResquestDTO request) {
        return getEstelamAsli(request).block();
    }


    private Mono<BouncedChequesByPersonInfoResponseDTO> getBouncedChequesByPersonInfo(BouncedChequesByPersonInfoRequestDTO request) {
        try {
            String endpoint = "/channelServices/1.0/getBouncedChequesByPersonInfo";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling getBouncedChequesByPersonInfo CallReferenceId: {} request [{}]",
                    request.getNationalId(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: getBouncedChequesByPersonInfo successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, BouncedChequesByPersonInfoResponseDTO.class);
                        } else {
                            if (apiResponse.getHttpcode() == 400) {

                                EbankingErrorResponseDTO ebankingErrorResponseDTO =
                                        externalApiCallService.castToDto(apiResponse, EbankingErrorResponseDTO.class);

                                throw new BaseException(ebankingErrorResponseDTO.getDescription().getFaIr(),
                                        SAMA_CHECK_API_ERROR.getCode(),
                                        fmt("getBouncedChequesByPersonInfo httpCode=400 nationalId=%s",
                                                request.getNationalId()));

                            } else {
                                log.error("ParsianService: getBouncedChequesByPersonInfo failed  HttpStatus [{}]  Response Body [{}]",
                                        apiResponse.getHttpcode(), apiResponse.getBody());

                                throw new BaseException(SAMA_CHECK_API_ERROR.getMessage(),
                                        SAMA_CHECK_API_ERROR.getCode(),
                                        fmt("getBouncedChequesByPersonInfo httpCode=%s nationalId=%s",
                                                apiResponse.getHttpcode(), request.getNationalId()));
                            }

                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: getBouncedChequesByPersonInfo successful  CallReferenceId: {}",
                                    request.getNationalId())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: getBouncedChequesByPersonInfo error  CallReferenceId: {} request [{}] Error: {}",
                                    request.getNationalId(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing getBouncedChequesByPersonInfo request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public BouncedChequesByPersonInfoResponseDTO bouncedChequesByPersonInfo(BouncedChequesByPersonInfoRequestDTO request) {
        return getBouncedChequesByPersonInfo(request).block();
    }

    private Mono<ConvertDepositNumberToIbanResponseDto> convertDepositNumberToIban(ConvertDepositNumberToIbanDto request) {
        try {
            String endpoint = "/channelServices/1.0/convertDepositNumberToIban";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling convertDepositNumberToIban DepositNumber: {} request [{}]",
                    request.getDepositNumber(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: convertDepositNumberToIban successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, ConvertDepositNumberToIbanResponseDto.class);
                        } else {
                            if (apiResponse.getHttpcode() == 400) {

                                EbankingErrorResponseDTO ebankingErrorResponseDTO =
                                        externalApiCallService.castToDto(apiResponse, EbankingErrorResponseDTO.class);

                                throw new BaseException(ebankingErrorResponseDTO.getDescription().getFaIr(),
                                        IBAN_INQUYIY_API_ERROR.getCode(),
                                        fmt("convertDepositNumberToIban httpCode=400 depositNumber=%s",
                                                request.getDepositNumber()));

                            } else {
                                log.error("ParsianService: convertDepositNumberToIban failed  HttpStatus [{}]  Response Body [{}]",
                                        apiResponse.getHttpcode(), apiResponse.getBody());

                                throw new BaseException(IBAN_INQUYIY_API_ERROR.getMessage(),
                                        IBAN_INQUYIY_API_ERROR.getCode(),
                                        fmt("convertDepositNumberToIban httpCode=%s depositNumber=%s",
                                                apiResponse.getHttpcode(), request.getDepositNumber()));
                            }

                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: convertDepositNumberToIban successful  DepositNumber: {}",
                                    request.getDepositNumber())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: convertDepositNumberToIban error  DepositNumber: {} request [{}] Error: {}",
                                    request.getDepositNumber(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing convertDepositNumberToIban request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public ConvertDepositNumberToIbanResponseDto getconvertDepositNumberToIban(ConvertDepositNumberToIbanDto request) {
        return convertDepositNumberToIban(request).block();
    }


    private Mono<SendNotificationResponse> sendNotification(SendNotificationRequest request) {
        try {
            String endpoint = "/channelServices/1.0/sendSmsForSelectedMobileNumber";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling sendNotification MobileNumber: {} request [{}]",
                    request.getMobileNumber(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: sendNotification successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, SendNotificationResponse.class);
                        } else {
                            if (apiResponse.getHttpcode() == 400) {

                                EbankingErrorResponseDTO ebankingErrorResponseDTO =
                                        externalApiCallService.castToDto(apiResponse, EbankingErrorResponseDTO.class);

                                throw new BaseException(ebankingErrorResponseDTO.getDescription().getFaIr(),
                                        GET_SEND_NOTIFICATION_SMS_API_ERROR.getCode(),
                                        fmt("sendNotification httpCode=400 mobileNumber=%s",
                                                request.getMobileNumber()));

                            } else {
                                log.error("ParsianService: sendNotification failed  HttpStatus [{}]  Response Body [{}]",
                                        apiResponse.getHttpcode(), apiResponse.getBody());

                                throw new BaseException(GET_SEND_NOTIFICATION_SMS_API_ERROR.getMessage(),
                                        GET_SEND_NOTIFICATION_SMS_API_ERROR.getCode(),
                                        fmt("sendNotification httpCode=%s mobileNumber=%s",
                                                apiResponse.getHttpcode(), request.getMobileNumber()));
                            }

                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: sendNotification successful  MobileNumber: {}",
                                    request.getMobileNumber())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: sendNotification error  MobileNumber: {} request [{}] Error: {}",
                                    request.getMobileNumber(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing sendNotification request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public SendNotificationResponse getSendNotification(SendNotificationRequest request) {
        return sendNotification(request).block();
    }


    private Mono<SettlementInquiryByTaxIdResponse> settlementInquiryByTaxId(SettlementInquiryByTaxIdRequest request) {
        try {
            String endpoint = "/sitad/1.0/settlementInquiryByTaxId";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling settlementInquiryByTaxId taxId: {} request [{}]",
                    request.getTaxId(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: settlementInquiryByTaxId successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, SettlementInquiryByTaxIdResponse.class);
                        } else {
                            log.error("ParsianService: settlementInquiryByTaxId failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new BaseException(TAX_INQUIRY_API_ERROR.getMessage(), TAX_INQUIRY_API_ERROR.getCode(),
                                    fmt("settlementInquiryByTaxId httpCode=%s taxid=%s",
                                            apiResponse.getHttpcode(), request.getTaxId()));
                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: settlementInquiryByTaxId successful  taxid: {}",
                                    request.getTaxId())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: settlementInquiryByTaxId error  taxid: {} request [{}] Error: {}",
                                    request.getTaxId(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing otpGeneratorWithMobileNo request [{}] Error: {}", serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public SettlementInquiryByTaxIdResponse settlementInquiryByTaxIdBlock(SettlementInquiryByTaxIdRequest request) {
        return settlementInquiryByTaxId(request).block();
    }


    private Mono<InquiryTopManagerResponse> inquiryTopManager(InquiryTopManagerRequest request) {
        try {
            String endpoint = "/channelServices/1.0/inquiryTopManager";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling inquiryTopManager nationalCode: {} request [{}]",
                    request.getTheCCompany().getNationalCode(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: inquiryTopManager successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, InquiryTopManagerResponse.class);
                        } else {
                            log.error("ParsianService: inquiryTopManager failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new BaseException(INQUITY_TOP_MANGER_API_ERROR.getMessage(), INQUITY_TOP_MANGER_API_ERROR.getCode(),
                                    fmt("inquiryTopManager httpCode=%s nationalCode=%s",
                                            apiResponse.getHttpcode(), request.getTheCCompany().getNationalCode()));
                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: inquiryTopManager successful  nationalCode: {}",
                                    request.getTheCCompany().getNationalCode())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: inquiryTopManager error  nationalCode: {} request [{}] Error: {}",
                                    request.getTheCCompany().getNationalCode(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing inquiryTopManager request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public InquiryTopManagerResponse inquiryTopManagerBlock(InquiryTopManagerRequest request) {
        return inquiryTopManager(request).block();
    }


    private Mono<CustomerExistenceInquiryResponse> customerExistenceInquiry(CustomerExistenceInquiryRequest request) {
        try {
            String endpoint = "/channelServices/1.0/customerExistenceInquiry";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling customerExistenceInquiry nationalCode: {} request [{}]",
                    request.getNationalCodeNo(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: customerExistenceInquiry successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, CustomerExistenceInquiryResponse.class);
                        } else {
                            log.error("ParsianService: customerExistenceInquiry failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new BaseException(CUSTOMER_CHECK_API_ERROR.getMessage(), CUSTOMER_CHECK_API_ERROR.getCode(),
                                    fmt("customerExistenceInquiry httpCode=%s nationalCode=%s",
                                            apiResponse.getHttpcode(), request.getNationalCodeNo()));
                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: customerExistenceInquiry successful  nationalCode: {}",
                                    request.getNationalCodeNo())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: customerExistenceInquiry error  nationalCode: {} request [{}] Error: {}",
                                    request.getNationalCodeNo(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing customerExistenceInquiry request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public CustomerExistenceInquiryResponse customerExistenceInquiryBlock(CustomerExistenceInquiryRequest request) {
        return customerExistenceInquiry(request).block();
    }

    private Mono<GetDepositsResponse> getDeposits(GetDepositsRequest request) {
        try {
            String endpoint = "/channelServices/1.0/getDeposits";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling getDeposits Cif: {} request [{}]",
                    request.getCif(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: getDeposits successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, GetDepositsResponse.class);
                        } else {
                            log.error("ParsianService: getDeposits failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new BaseException(GET_DEPOSIT_API_ERROR.getMessage(), GET_DEPOSIT_API_ERROR.getCode(),
                                    fmt("getDeposits httpCode=%s Cif=%s",
                                            apiResponse.getHttpcode(), request.getCif()));
                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: getDeposits successful  Cif: {}",
                                    request.getCif())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: getDeposits error  Cif: {} request [{}] Error: {}",
                                    request.getCif(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing getDeposits request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public GetDepositsResponse getDepositsBlock(GetDepositsRequest request) {
        return getDeposits(request).block();
    }


    private Mono<BaratElectronicPayCommissionResponse> baratElectronicPayCommission(BaratElectronicPayCommissionRequest request) {
        try {
            String endpoint = "/channelServices/1.0/baratElectronicPayCommission";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling baratElectronicPayCommission baratNumber: {} request [{}]",
                    request.getBaratNumber(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: baratElectronicPayCommission successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, BaratElectronicPayCommissionResponse.class);
                        } else {
                            log.error("ParsianService: baratElectronicPayCommission failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new BaseException(PAY_COMMISSION_API_ERROR.getMessage(), PAY_COMMISSION_API_ERROR.getCode(),
                                    fmt("baratElectronicPayCommission httpCode=%s BaratNumber=%s",
                                            apiResponse.getHttpcode(), request.getBaratNumber()));
                        }
                    })
                    .doOnSuccess(
                            response -> log.info("ParsianService: baratElectronicPayCommission successful  BaratNumber: {}",
                                    request.getBaratNumber())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: baratElectronicPayCommission error  BaratNumber: {} request [{}] Error: {}",
                                    request.getBaratNumber(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing baratElectronicPayCommission request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public BaratElectronicPayCommissionResponse getbaratElectronicPayCommissionBlock(BaratElectronicPayCommissionRequest request) {
        return baratElectronicPayCommission(request).block();
    }


    private Mono<BaratElectronicInquiryPayCommissionResponse> baratElectronicInquiryPayCommissionRequest(BaratElectronicInquiryPayCommissionRequest request) {
        try {
            String endpoint = "/channelServices/1.0/baratElectronicInquiryPayCommissionTrackingCode";
            String url = parsianProperties.getServiceurl() + endpoint;


            // Get OAuth2 token
            String accessToken = oAuth2TokenService.getAccessToken();
            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("OAuth2 token is not available"));
            }


            // Prepare headers
            Map<String, String> headers = prepareHeaders(accessToken);

            log.error("ParsianService: Calling baratElectronicInquiryPayCommissionRequest clientTrackingCode: {} request [{}]",
                    request.getClientTrackingCode(), serializeRequest(request));

            // Make API call
            return externalApiCallService.postWithHeaders(url, request, headers)
                    .map(apiResponse -> {
                        if (apiResponse.getHttpcode() == 200) {
                            log.error("ParsianService: baratElectronicInquiryPayCommissionRequest successful  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());

                            return externalApiCallService.castToDto(apiResponse, BaratElectronicInquiryPayCommissionResponse.class);
                        } else {
                            log.error("ParsianService: baratElectronicInquiryPayCommissionRequest failed  HttpStatus [{}]  Response Body [{}]",
                                    apiResponse.getHttpcode(), apiResponse.getBody());
                            throw new BaseException(PAY_COMMISSION_API_ERROR.getMessage(), PAY_COMMISSION_API_ERROR.getCode(),
                                    fmt("baratElectronicInquiryPayCommissionRequest httpCode=%s clientTrackingCode=%s",
                                            apiResponse.getHttpcode(), request.getClientTrackingCode()));
                        }
                    })
                    .doOnSuccess(
                            response ->
                                    log.info("ParsianService: baratElectronicInquiryPayCommissionRequest successful  clientTrackingCode: {}",
                                            request.getClientTrackingCode())
                    )
                    .doOnError(
                            error -> log.error("ParsianService: baratElectronicInquiryPayCommissionRequest error  clientTrackingCode: {} request [{}] Error: {}",
                                    request.getClientTrackingCode(), serializeRequest(request), error.getMessage(), error)
                    );

        } catch (Exception e) {
            log.error("ParsianService: Error preparing baratElectronicInquiryPayCommissionRequest request [{}] Error: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }

    public BaratElectronicInquiryPayCommissionResponse getBaratElectronicInquiryPayCommissionRequestBlock(
            BaratElectronicInquiryPayCommissionRequest request) {
        return baratElectronicInquiryPayCommissionRequest(request).block();
    }


    private String serializeRequest(Object request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (Exception ex) {
            return String.valueOf(request);
        }
    }

    private Map<String, String> prepareHeaders(String accessToken) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("accept", "*/*");
        headers.put("Content-Type", MediaType.APPLICATION_JSON_VALUE);
        return headers;
    }
}
