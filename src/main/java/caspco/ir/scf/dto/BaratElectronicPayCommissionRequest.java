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
public class BaratElectronicPayCommissionRequest {

    @JsonProperty("externalRef")
    private String externalRef;

    @JsonProperty("baratNumber")
    private Long baratNumber;

    @JsonProperty("amount")
    private BigDecimal amount;

    @JsonProperty("clientTrackingCode")
    private String clientTrackingCode;

    @JsonProperty("branchCode")
    private Integer branchCode;
}
