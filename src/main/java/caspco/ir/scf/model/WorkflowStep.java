package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@Entity
@Table(name = "WORKFLOW_STEP")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkflowStep {

    @Id
    @Column(name = "WORKFLOW_STEP_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "workflow_step_seq")
    @SequenceGenerator(name = "workflow_step_seq", sequenceName = "WORKFLOW_STEP_SEQ", allocationSize = 1)
    private BigDecimal workflowStepId;

    @Column(name = "STEP_CODE", length = 50, unique = true, nullable = false)
    private String stepCode; // e.g., "BUYER_REGISTER", "SELLER_ACCEPT", "BANK_CHECK"

    @Column(name = "STEP_NAME", length = 200, nullable = false)
    private String stepName; // e.g., "Buyer Register Request"

    @Column(name = "STEP_NAME_FOR_USER", length = 200)
    private String stepNameForUser; // English name

    @Column(name = "CONFIRM_COMMENTS", length = 200)
    private String confirmComments; // English name



    @Column(name = "STEP_ORDER")
    private BigDecimal stepOrder; // Order in workflow

    @Column(name = "ACTOR_TYPE", length = 50)
    private String actorType; // BUYER, SELLER, BANK, THIRD_PARTY_1, THIRD_PARTY_2

    @Column(name = "CREDIT_TYPE_ID", insertable = false, updatable = false)
    private BigDecimal creditTypeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CREDIT_TYPE_ID", referencedColumnName = "CREDIT_TYPE_ID", insertable = false, updatable = false)
    private CreditType creditType;

    @Column(name = "ALLOWED_ROLES", length = 500)
    private String allowedRoles; // Comma-separated: USER,BRANCH,ADMIN

    @Column(name = "ALLOWED_ACTIONS", length = 500)
    private String allowedActions; // Comma-separated: NEXT,CANCEL,REJECT,EDIT,BACK

    @Column(name = "IS_ACTIVE", precision = 1, scale = 0)
    private BigDecimal isActive;

    @Column(name = "IS_CONFIRM_COMMENTS", precision = 1, scale = 0)
    private Integer isConfirmComments;



    @Column(name = "RETRY_COUNT", precision = 2, scale = 0)
    private Integer RETRY_COUNT;

    @Column(name = "RETRY_FAIL_ID", precision = 3, scale = 0)
    private Integer RETRY_FAIL_ID;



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

