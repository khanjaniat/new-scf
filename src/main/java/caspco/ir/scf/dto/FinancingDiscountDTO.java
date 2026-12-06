package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancingDiscountDTO {
    private BigDecimal financingDiscountsId;
    private BigDecimal financingRequestId;
    private BigDecimal allocationId;
    private BigDecimal providerId;
    private String providerName;
    private BigDecimal discountAmount;
    private BigDecimal discountRate;
    private BigDecimal netPaidAmount;
    private LocalDateTime discountDate;
}
