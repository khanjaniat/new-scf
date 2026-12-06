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
public class WorkflowStepWithTimelineDTO {
    private BigDecimal workflowStepId;
    private String stepCode;
    private String stepName;
    private String stepNameForUser;
    private String confirmComments;
    private BigDecimal stepOrder;
    private String actorType;
    private String status;
    private Boolean successPass;
    private LocalDateTime enteredAt;
    private LocalDateTime exitedAt;
    private Long durationMinutes;
    private Integer stepIndex;
    private boolean isConfirmComments;
}
