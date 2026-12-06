package caspco.ir.scf.dto;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NonComplianceBaratRequest {

    @JsonProperty("senderBranchSwiftCode")
    private String senderBranchSwiftCode;

    @JsonProperty("callReferenceId")
    private String callReferenceId;

    @JsonProperty("baratCode")
    private String baratCode;

    @JsonProperty("issuerNationalId")
    private String issuerNationalId;

    @JsonProperty("issuerCustomerType")
    private String issuerCustomerType; // LEGAL or REAL
}
