package caspco.ir.scf.dto;

import caspco.ir.scf.model.FinancingRequests;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancingRequestWithRemainingDTO {
    private FinancingRequests financingRequest;
    private BigDecimal remainingAmount;
}
