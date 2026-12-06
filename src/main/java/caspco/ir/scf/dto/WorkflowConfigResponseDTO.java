package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowConfigResponseDTO {

    private BigDecimal workflowConfigId;
    private BigDecimal providerBranchId;
    private String providerBranchCode;
    private String providerBranchName;
    private BigDecimal creditTypeId;
    private String creditTypeName;
    private BigDecimal bankApprovalSteps;
    private boolean step1;
    private boolean step2;
    private boolean step3;
    private BigDecimal isActive;
}
