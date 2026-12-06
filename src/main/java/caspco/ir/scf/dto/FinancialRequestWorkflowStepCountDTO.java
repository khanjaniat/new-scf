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
public class FinancialRequestWorkflowStepCountDTO {
    private BigDecimal workflowStepId;
    private String stepCode;
    private String stepName;
    private BigDecimal creditType;
    private String creditTypeName;
    private long count;
}
