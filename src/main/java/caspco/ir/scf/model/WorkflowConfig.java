package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@Entity
@Table(name = "WORKFLOW_CONFIG")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkflowConfig {

    @Id
    @Column(name = "WORKFLOW_CONFIG_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "workflow_config_seq")
    @SequenceGenerator(name = "workflow_config_seq", sequenceName = "WORKFLOW_CONFIG_SEQ", allocationSize = 1)
    private BigDecimal workflowConfigId;

    @Column(name = "PROVIDER_BRANCH_ID", nullable = false)
    private BigDecimal providerBranchId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PROVIDER_BRANCH_ID", referencedColumnName = "PROVIDER_BRANCH_ID", insertable = false, updatable = false)
    private ProviderBranch providerBranch;

    @Column(name = "CREDIT_TYPE_ID")
    private BigDecimal creditTypeId; // NULL = applies to all credit types, otherwise specific credit type

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CREDIT_TYPE_ID", referencedColumnName = "CREDIT_TYPE_ID", insertable = false, updatable = false)
    private CreditType creditType;

    @Column(name = "BANK_APPROVAL_STEPS", nullable = false)
    private BigDecimal bankApprovalSteps; // 1, 2, or 3

    @Column(name = "STEP_1_STEP_ID")
    private BigDecimal step1StepId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STEP_1_STEP_ID", referencedColumnName = "WORKFLOW_STEP_ID", insertable = false, updatable = false)
    private WorkflowStep step1Step;

    @Column(name = "STEP_2_STEP_ID")
    private BigDecimal step2StepId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STEP_2_STEP_ID", referencedColumnName = "WORKFLOW_STEP_ID", insertable = false, updatable = false)
    private WorkflowStep step2Step;

    @Column(name = "STEP_3_STEP_ID")
    private BigDecimal step3StepId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STEP_3_STEP_ID", referencedColumnName = "WORKFLOW_STEP_ID", insertable = false, updatable = false)
    private WorkflowStep step3Step;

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

