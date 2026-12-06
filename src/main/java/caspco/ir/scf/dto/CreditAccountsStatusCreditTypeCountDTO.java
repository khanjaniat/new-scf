package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditAccountsStatusCreditTypeCountDTO {
    private BigDecimal status;
    private String statusName;
    private BigDecimal creditType;
    private String creditTypeName;
    private long count;
    private BigDecimal totalAmoun;
    private BigDecimal utilizedAmount;
    private BigDecimal remainAmount;
}
