package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PaymentResponseDTO {

    @JsonProperty("requestId")
    private String govId;

    @JsonProperty("tpn")
    private String tpn;

    @JsonProperty("state")
    private String state;

    @JsonProperty("stateFa")
    private String stateFa;


    @JsonProperty("callBackUrl")
    private String callBackUrl;

    @JsonProperty("amount")
    private Long amount;

    @JsonProperty("transactionId")
    private String transactionId;

    @JsonProperty("sign")
    private String sign;


}
