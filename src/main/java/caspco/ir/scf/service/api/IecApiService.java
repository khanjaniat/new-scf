package caspco.ir.scf.service.api;

import caspco.ir.scf.config.IecProperties;
import caspco.ir.scf.dto.IECConfirmRequestDto;
import caspco.ir.scf.dto.IecTransactionStatus;
import caspco.ir.scf.dto.IECTransactionRequestDto;
import caspco.ir.scf.dto.IECTransactionResponseDto;
import caspco.ir.scf.exception.BaseException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import static caspco.ir.scf.exception.ErrorCode.*;
import static caspco.ir.scf.exception.ExceptionLog.fmt;

@Slf4j
@Service
@RequiredArgsConstructor
public class IecApiService {


    private final ExternalApiCallService externalApiCallService;
    private final IecProperties iecProperties;
    private final ObjectMapper objectMapper;


    public Mono<IECTransactionResponseDto> transactionRequest(IECTransactionRequestDto request) {
        try {
            String url = iecProperties.getUrlApi()+ "/service/payment/transactionRequest";
            Map<String, String> form = toTransactionRequestForm(request);

            String formBody = form.entrySet().stream()
                    .map(e -> e.getKey() + "=" + e.getValue())
                    .collect(Collectors.joining("&"));

            log.error("IecApiService: transactionRequest  orderId={} identifier={}  body={}",
                     request.getOrderId(), request.getIdentifier(), formBody);


            return externalApiCallService.postFormUrlEncodedOptionalHeaders(url, form, iecOptionalHeaders())
                    .map(apiResponse -> {
                        log.error("IecApiService: transactionRequest orderId={} httpCode={} Body={}",
                                request.getOrderId(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == null || apiResponse.getHttpcode() != 200) {
                            throw new BaseException(TRANSACTION_REQUEST_API_ERROR.getMessage(),
                                    TRANSACTION_REQUEST_API_ERROR.getCode(),
                                    fmt("IecApiService.transactionRequest httpCode=%s orderId=%s identifier=%s",
                                            apiResponse.getHttpcode(), request.getOrderId(), request.getIdentifier()));
                        }
                        return parseIecPaymentResponse(apiResponse.getBody());
                    })
                    .doOnError(error -> log.error("IecApiService: transactionRequest orderId={} request [{}] error: {}",
                            request.getOrderId(), serializeRequest(request), error.getMessage(), error));
        } catch (Exception e) {
            log.error("IecApiService: Error preparing transactionRequest request [{}]: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }



    public IECTransactionResponseDto getTransactionRequestBlocking(IECTransactionRequestDto request) {
        return transactionRequest(request).block(Duration.ofSeconds(60));
    }


    public Mono<IECTransactionResponseDto> confirmRequest(IECConfirmRequestDto request) {
        try {
            String url = iecProperties.getUrlApi() + "/service/payment/transactionConfirm";
            Map<String, String> form = toConfirmRequestForm(request);

            log.error("IecApiService: confirmRequest  transactionId={}  keys={}",
                    url, request.getTransactionId(),   form.keySet());


            return externalApiCallService.postFormUrlEncodedOptionalHeaders(url, form, iecOptionalHeaders())
                    .map(apiResponse -> {
                        log.error("IecApiService: confirmRequest transactionId={} httpCode={} Body={}",
                                request.getTransactionId(), apiResponse.getHttpcode(), apiResponse.getBody());
                        if (apiResponse.getHttpcode() == null || apiResponse.getHttpcode() != 200) {
                            throw new BaseException(TRANSACTION_CONFIRM_API_ERROR.getMessage(),
                                    TRANSACTION_CONFIRM_API_ERROR.getCode(),
                                    fmt("IecApiService.confirmRequest httpCode=%s transactionId=%s",
                                            apiResponse.getHttpcode(), request.getTransactionId()));
                        }
                        return parseIecPaymentResponse(apiResponse.getBody());
                    })
                    .doOnError(error -> log.error("IecApiService: confirmRequest transactionId={} request [{}] error: {}",
                            request.getTransactionId(), serializeRequest(request), error.getMessage(), error));
        } catch (Exception e) {
            log.error("IecApiService: Error preparing confirmRequest request [{}]: {}",
                    serializeRequest(request), e.getMessage(), e);
            return Mono.error(e);
        }
    }



    public IECTransactionResponseDto getConfirmRequestBlocking(IECConfirmRequestDto request) {
        return confirmRequest(request).block(Duration.ofSeconds(60));
    }

    private String serializeRequest(Object request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (Exception ex) {
            return String.valueOf(request);
        }
    }

    private Map<String, String> iecOptionalHeaders() {

        return null;

    }
    private static Map<String, String> toTransactionRequestForm(IECTransactionRequestDto r) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("merchant_id", nullToEmpty(r.getMerchantId()));
        m.put("terminal_id", nullToEmpty(r.getTerminalId()));
        m.put("order_id", nullToEmpty(r.getOrderId()));
        m.put("revert_url", nullToEmpty(r.getRevertUrl()));
        m.put("transaction_amount", String.valueOf(r.getTransactionAmount()));
        m.put("date", nullToEmpty(r.getDate()));
        m.put("time", nullToEmpty(r.getTime()));
        m.put("metadata", nullToEmpty(r.getMetadata()));
        m.put("identifier", nullToEmpty(r.getIdentifier()));
        m.put("sign", nullToEmpty(r.getSign()));
        return m;
    }


    private static Map<String, String> toConfirmRequestForm(IECConfirmRequestDto r) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("merchant_id", nullToEmpty(r.getMerchantId()));
        m.put("terminal_id", nullToEmpty(r.getTerminalId()));
        m.put("transaction_id", nullToEmpty(r.getTransactionId()));
        m.put("sign", nullToEmpty(r.getSign()));
        return m;
    }


    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }


    private IECTransactionResponseDto parseIecPaymentResponse(String body) {
        if (body == null || body.isBlank()) {
            return IECTransactionResponseDto.builder()
                    .rawResponseText("")
                    .status("")
                    .statusMessage(IecTransactionStatus.messageFor(""))
                    .transactionId(null)
                    .build();
        }
        String trimmed = body.trim();
        if (trimmed.startsWith("{")) {
            try {
                IECTransactionResponseDto dto = objectMapper.readValue(trimmed, IECTransactionResponseDto.class);
                if (dto.getStatus() != null) {
                    dto.setStatusMessage(IecTransactionStatus.messageFor(dto.getStatus()));
                }
                if (dto.getRawResponseText() == null) {
                    dto.setRawResponseText(trimmed);
                }
                return dto;
            } catch (Exception e) {
                log.warn("IecApiService: body looked like JSON but parse failed: {}", e.getMessage());
                return IECTransactionResponseDto.builder()
                        .rawResponseText(trimmed)
                        .status("PARSE_ERROR")
                        .statusMessage(IecTransactionStatus.messageFor("PARSE_ERROR"))
                        .build();
            }
        }

        String[] split = trimmed.split(",", 2);
        String statusPart = split[0].trim();
        String transactionPart = split.length > 1 ? split[1].trim() : null;

        return IECTransactionResponseDto.builder()
                .rawResponseText(trimmed)
                .status(statusPart)
                .statusMessage(IecTransactionStatus.messageFor(statusPart))
                .transactionId(transactionPart)
                .build();
    }
}
