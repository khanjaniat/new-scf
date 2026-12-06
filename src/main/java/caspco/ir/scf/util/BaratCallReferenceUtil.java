package caspco.ir.scf.util;

import caspco.ir.scf.dto.DssPdfSignRequest;
import caspco.ir.scf.dto.DssPdfSignResponse;
import caspco.ir.scf.service.api.DssApiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
@Slf4j
public class BaratCallReferenceUtil {

    private final DssApiService dssApiService;

    /**
     * Format: BRTANSB(7) + epochSeconds(10) + financingRequestId(padded) = 29 chars
     */
    public String generateCallReferenceId(BigDecimal financingRequestsId) {
        long epochSeconds = System.currentTimeMillis() / 1000;
        String epochStr = String.valueOf(epochSeconds);

        int remainingLength = 29 - 7 - epochStr.length(); // Typically 29 - 7 - 10 = 12

        String idStr = financingRequestsId.toString();

        String paddedId;
        if (idStr.length() > remainingLength) {
            paddedId = idStr.substring(idStr.length() - remainingLength); // Take last N digits
        } else {
            paddedId = String.format("%0" + remainingLength + "d", Long.parseLong(idStr));
        }

        String callReferenceId = "BRTANSB" + epochStr + paddedId;

        // Ensure exactly 29 characters
        if (callReferenceId.length() != 29) {
            if (callReferenceId.length() > 29) {
                callReferenceId = callReferenceId.substring(0, 29);
            } else {
                callReferenceId = String.format("%-29s", callReferenceId).replace(' ', '0');
            }
        }

        return callReferenceId;
    }

    public String dssSign(String doc, BigDecimal financingRequestsId) {
        DssPdfSignRequest buildDssPdfSignRequest = DssPdfSignRequest.builder()
                .data(doc)
                .dsProfile("1")
                .build();

        DssPdfSignResponse dssPdfSignBlocking = dssApiService.getDssPdfSignBlocking(buildDssPdfSignRequest);

        if (dssPdfSignBlocking.getStatusCode() != 200) {
            log.error("BaratCallReferenceUtil dssSign FinancingRequestsId={} dss statusCode {}  error {} is fail!!!!!!",
                    financingRequestsId, dssPdfSignBlocking.getStatusCode(), dssPdfSignBlocking.getError());
            return null;
        }

        return dssPdfSignBlocking.getResult();
    }
}
