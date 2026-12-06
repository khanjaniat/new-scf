package caspco.ir.scf.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;


@Entity
@Table(name = "WORKFLOW_HISTORY")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkflowHistory {

    @Id
    @Column(name = "WORKFLOW_HISTORY_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "workflow_history_seq")
    @SequenceGenerator(name = "workflow_history_seq", sequenceName = "WORKFLOW_HISTORY_SEQ", allocationSize = 1)
    private BigDecimal workflowHistoryId;

    @Column(name = "FINANCING_REQUESTS_ID", nullable = false)
    private BigDecimal financingRequestsId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FINANCING_REQUESTS_ID", referencedColumnName = "FINANCING_REQUESTS_ID", insertable = false, updatable = false)
    @JsonIgnore
    private FinancingRequests financingRequests;

    @Column(name = "FROM_STEP_ID")
    private BigDecimal fromStepId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FROM_STEP_ID", referencedColumnName = "WORKFLOW_STEP_ID", insertable = false, updatable = false)
    @JsonIgnore
    private WorkflowStep fromStep;

    @Column(name = "TO_STEP_ID", nullable = false)
    private BigDecimal toStepId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "TO_STEP_ID", referencedColumnName = "WORKFLOW_STEP_ID", insertable = false, updatable = false)
    @JsonIgnore
    private WorkflowStep toStep;

    @Column(name = "ACTION_BY_USER_ID")
    private BigDecimal actionByUserId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ACTION_BY_USER_ID", referencedColumnName = "USER_ID", insertable = false, updatable = false)
    @JsonIgnore
    private User actionByUser;

    @Column(name = "ACTION_TYPE", length = 50)
    private String actionType; // APPROVE, REJECT, EDIT, ASSIGN, etc.

    @Column(name = "COMMENTS", length = 2000)
    private String comments;


    @Column(name = "ACTION_DATE", nullable = false)
    private LocalDateTime actionDate;

    @PrePersist
    protected void onCreate() {
        if (actionDate == null) {
            actionDate = LocalDateTime.now();
        }
    }
}

