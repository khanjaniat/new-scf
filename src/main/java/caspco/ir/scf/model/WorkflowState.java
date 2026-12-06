package caspco.ir.scf.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@Entity
@Table(name = "WORKFLOW_STATE")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkflowState {

    @Id
    @Column(name = "WORKFLOW_STATE_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "workflow_state_seq")
    @SequenceGenerator(name = "workflow_state_seq", sequenceName = "WORKFLOW_STATE_SEQ", allocationSize = 1)
    private BigDecimal workflowStateId;

    @Column(name = "FINANCING_REQUESTS_ID", nullable = false)
    private BigDecimal financingRequestsId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FINANCING_REQUESTS_ID", referencedColumnName = "FINANCING_REQUESTS_ID", insertable = false, updatable = false)
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private FinancingRequests financingRequests;

    @Column(name = "CURRENT_STEP_ID", nullable = false)
    private BigDecimal currentStepId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CURRENT_STEP_ID", referencedColumnName = "WORKFLOW_STEP_ID", insertable = false, updatable = false)
    @JsonIgnore
    private WorkflowStep currentStep;

    @Column(name = "ASSIGNED_TO_USER_ID")
    private BigDecimal assignedToUserId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ASSIGNED_TO_USER_ID", referencedColumnName = "USER_ID", insertable = false, updatable = false)
    @JsonIgnore
    private User assignedToUser;

    @Column(name = "ASSIGNED_TO_BRANCH_ID")
    private BigDecimal assignedToBranchId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ASSIGNED_TO_BRANCH_ID", referencedColumnName = "PROVIDER_BRANCH_ID", insertable = false, updatable = false)
    @JsonIgnore
    private ProviderBranch assignedToBranch;

    @Column(name = "STATUS", length = 50)
    private String status; // PENDING, IN_PROGRESS, COMPLETED, REJECTED, CANCELLED

    @Column(name = "COMMENTS", length = 2000)
    private String comments;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @Column(name = "COMPLETED_DATE")
    private LocalDateTime completedDate;

    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
        if (modifyDate == null) {
            modifyDate = LocalDateTime.now();
        }
        if (status == null) {
            status = "PENDING";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        modifyDate = LocalDateTime.now();
    }
}

