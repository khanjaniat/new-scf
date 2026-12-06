package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowStepResponseDTO {
    private BigDecimal workflowStepId;
    private String stepCode;
    private String stepName;
    private String stepNameForUser;
    private String confirmComments;
    private BigDecimal stepOrder;
    private String actorType;
    private BigDecimal creditTypeId;
    private String allowedRoles;
    private String allowedActions;
    private Boolean isConfirmComments;
}
