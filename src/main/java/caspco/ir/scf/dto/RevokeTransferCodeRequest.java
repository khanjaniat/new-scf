package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RevokeTransferCodeRequest {

    @JsonProperty("senderBranchSwiftCode")
    private String senderBranchSwiftCode;

    @JsonProperty("callReferenceId")
    private String callReferenceId;


    @JsonProperty("issuerNationalIdNumber")
    private String issuerNationalIdNumber;

    @JsonProperty("issuerCustomerType")
    private String issuerCustomerType; // LEGAL or REAL

    @JsonProperty("amount")
    private BigDecimal amount;

    @JsonProperty("transferId")
    private BigDecimal transferId;

    @JsonProperty("transferType")
    private String transferType;
}

