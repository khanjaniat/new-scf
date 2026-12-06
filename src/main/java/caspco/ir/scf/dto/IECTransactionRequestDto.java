package caspco.ir.scf.dto;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IECTransactionRequestDto {
    @JsonProperty("merchant_id")
    private String merchantId;

    @JsonProperty("terminal_id")
    private String terminalId;

    @JsonProperty("order_id")
    private String orderId;

    @JsonProperty("revert_url")
    private String revertUrl;

    @JsonProperty("transaction_amount")
    private Integer transactionAmount;

    @JsonProperty("date")
    private String date;

    @JsonProperty("time")
    private String time;

    @JsonProperty("metadata")
    private String metadata;

    @JsonProperty("identifier")
    private String identifier;



    @JsonProperty("sign")
    private String sign;

}
