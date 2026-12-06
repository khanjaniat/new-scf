package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllowedActionsResponseDTO {
    
    private BigDecimal financingRequestsId;
    private BigDecimal currentStepId;
    private String currentStepCode;
    private String currentStepName;
    private String userRole;
    private List<String> allowedActions; // NEXT, CANCEL, REJECT, EDIT, BACK,PASS
    private boolean canPerformAction;
}

