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
public class WorkflowStepScfParamResponseDTO {

    private BigDecimal workflowStepId;
    private String stepCode;
    private String stepName;
    private String stepNameForUser;
    private BigDecimal creditTypeId;
    private BigDecimal stepOrder;


    private Long id;
    private String value;
    private Integer isEnable;
    private String description;
}
