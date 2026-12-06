package caspco.ir.scf.dto;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IECPayTransactionDto {

    @JsonProperty("status")
    private String status;

    @JsonProperty("order_id")
    private String orderId;

    @JsonProperty("transaction_id")
    private String transactionId;

    @JsonProperty("trace")
    private Long trace;

    @JsonProperty("rrn")
    private Long rrn;

    @JsonProperty("sign")
    private String sign;


    public static IECPayTransactionDto fromUrlEncodedForm(Map<String, String> form) {
        Map<String, String> f = form != null ? form : Map.of();
        return builder()
                .status(f.get("status"))
                .orderId(f.get("order_id"))
                .transactionId(f.get("transaction_id"))
                .trace(parseLongOrNull(f.get("trace")))
                .rrn(parseLongOrNull(f.get("rrn")))
                .sign(f.get("sign"))
                .build();
    }

    private static Long parseLongOrNull(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static boolean isSuccess(String status) {
        if (status == null) {
            return false;
        }
        String s = status.trim();
        return "00".equals(s) || "0".equals(s);
    }
}
