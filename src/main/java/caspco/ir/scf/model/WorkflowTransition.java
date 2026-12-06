package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@Entity
@Table(name = "WORKFLOW_TRANSITION")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkflowTransition {

    @Id
    @Column(name = "WORKFLOW_TRANSITION_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "workflow_transition_seq")
    @SequenceGenerator(name = "workflow_transition_seq", sequenceName = "WORKFLOW_TRANSITION_SEQ", allocationSize = 1)
    private BigDecimal workflowTransitionId;

    @Column(name = "FROM_STEP_ID", nullable = false)
    private BigDecimal fromStepId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FROM_STEP_ID", referencedColumnName = "WORKFLOW_STEP_ID", insertable = false, updatable = false)
    private WorkflowStep fromStep;

    @Column(name = "TO_STEP_ID", nullable = false)
    private BigDecimal toStepId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "TO_STEP_ID", referencedColumnName = "WORKFLOW_STEP_ID", insertable = false, updatable = false)
    private WorkflowStep toStep;

    @Column(name = "ACTION_TYPE", length = 50)
    private String actionType; // NEXT, PASS, REJECT, FAIL - which action triggers this transition. Null = default (first transition)

    @Column(name = "CONDITION_TYPE", length = 50)
    private String conditionType; // ALWAYS, CONDITIONAL, MANUAL

    @Column(name = "CONDITION_EXPRESSION", length = 1000)
    private String conditionExpression; // Optional condition expression

    @Column(name = "IS_ACTIVE", precision = 1, scale = 0)
    private BigDecimal isActive;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
        if (modifyDate == null) {
            modifyDate = LocalDateTime.now();
        }
        if (isActive == null) {
            isActive = BigDecimal.ONE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        modifyDate = LocalDateTime.now();
    }
}

