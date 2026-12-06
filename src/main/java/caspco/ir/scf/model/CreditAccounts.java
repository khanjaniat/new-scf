package caspco.ir.scf.model;

import caspco.ir.scf.dto.CreditAccountsResponseDTO;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.annotations.DynamicUpdate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.sql.Blob;
import java.time.LocalDateTime;
import java.util.Date;

@Entity
@Table(name = "CREDIT_ACCOUNTS")
@DynamicUpdate
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditAccounts {

    @Id
    @Column(name = "CREDIT_ACCOUNTS_ID")
//    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "credit_request_seq")
//    @SequenceGenerator(name = "credit_request_seq", sequenceName = "CREDIT_REQUEST_SEQ", allocationSize = 1)
    private BigDecimal creditAccountsId;


    @Column(name = "SCF_PROGRAM_ID", insertable = false, updatable = false)
    private BigDecimal scfProgramId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SCF_PROGRAM_ID", referencedColumnName = "SCF_PROGRAMS_ID")
    @JsonIgnore
    private ScfPrograms scfProgram;


    @Column(name = "COMPANY_ID", insertable = false, updatable = false)
    private BigDecimal companyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COMPANY_ID", referencedColumnName = "COMPANY_ID")
    @JsonIgnore
    private Company company;

    @Column(name = "TOTAL_LIMIT", precision = 20, scale = 2)
    private BigDecimal totalLimit;

    @Column(name = "UTILIZED_AMOUNT", precision = 20, scale = 2)
    private BigDecimal utilizedAmount;

    @Column(name = "AVAILABLE_AMOUNT", length = 20)
    private BigDecimal availableAmount;

    @Column(name = "STATUS")
    private BigDecimal status;

    @Column(name = "BRANCH_ID", length = 6)
    private BigDecimal branchId;

    @Column(name = "CREDIT_ACCOUNTS_CODE", length = 100)
    private String creditAccountsCode;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STATUS", referencedColumnName = "CREDIT_ACCOUNTS_STATUS_ID", insertable = false, updatable = false)
    @JsonIgnore
    private CreditAccountsStatus creditAccountsStatus;

    @Column(name = "CREDIT_TYPE")
    private BigDecimal creditType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CREDIT_TYPE", referencedColumnName = "CREDIT_TYPE_ID", insertable = false, updatable = false)
    private CreditType creditTypeEntity;

    @Column(name = "START_DATE", nullable = false)
    private Date startDate;

    @Column(name = "END_DATE", nullable = false)
    private Date endDate;

    @Column(name = "CREDIT_APPROVAL_DATE")
    private Date creditApprovalDate;

    @Column(name = "CREDIT_APPROVAL_NO", length = 20)
    private String creditApprovalNo;


    @Lob
    @Column(name = "CREDIT_APPROVAL_DOC", precision = 1, scale = 0)
    private Blob creditApprovalDoc;

    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
    }



    @PostPersist
    protected void onPostPersist() {
        // Generate program name after ID is assigned
        if (creditAccountsCode != null && (creditAccountsCode == null || creditAccountsCode.isEmpty())) {
            this.creditAccountsCode = "CRE-" + creditAccountsCode;

        }
    }

    public CreditAccountsResponseDTO toCreditAccountsResponseDTO() {
        String companyName = null;
        String scfProgramCode = null;
        String nationalId = null;

        if (this.scfProgram != null) {
            scfProgramCode = this.scfProgram.getProgramCode();

            // Get company name and nationalId from scfProgram's company relationship
            if (this.scfProgram.getCompany() != null) {
                companyName = this.scfProgram.getCompany().getName();
                nationalId = this.scfProgram.getCompany().getNationalId();
            }
        }

        // Build the credit account item
        CreditAccountsResponseDTO.CreditAccountItem creditAccountItem = CreditAccountsResponseDTO.CreditAccountItem.builder()
                .creditType(this.creditType)
                .branchId(this.branchId)
                .creditAccountsId(this.creditAccountsId)
                .createDate(this.createDate)
                .status(this.status)
                .totalLimit(this.totalLimit)
                .utilizedAmount(this.utilizedAmount)
                .availableAmount(this.availableAmount)
                .creditApprovalNo(this.creditApprovalNo)
                .creditApprovalDate(this.creditApprovalDate)
                // statusNameUser and statusNameBranch should be set from outside if needed
                .statusNameUser(null)
                .statusNameBranch(null)
                .build();

        // Build credit type summary item
        CreditAccountsResponseDTO.CreditTypeSummary summaryItem = CreditAccountsResponseDTO.CreditTypeSummary.builder()
                .creditType(this.creditType)
                .totalLimit(this.totalLimit)
                .utilizedAmount(this.utilizedAmount)
                .availableAmount(this.availableAmount)
                .build();

        // Build the full response DTO
        return CreditAccountsResponseDTO.builder()
                .companyId(this.companyId)
                .scfProgramId(this.scfProgramId)
                .companyName(companyName)
                .scfProgramCode(scfProgramCode)
                .nationalId(nationalId)
                .creditAccountsSummary(java.util.Collections.singletonList(summaryItem))
                .creditAccounts(java.util.Collections.singletonList(creditAccountItem))
                .build();
    }

    public CreditAccountsResponseDTO toCreditAccountsResponseDTO(String statusNameUser, String statusNameBranch) {
        String companyName = null;
        String scfProgramCode = null;
        String nationalId = null;

        if (this.scfProgram != null) {
            scfProgramCode = this.scfProgram.getProgramCode();

            // Get company name and nationalId from scfProgram's company relationship
            if (this.scfProgram.getCompany() != null) {
                companyName = this.scfProgram.getCompany().getName();
                nationalId = this.scfProgram.getCompany().getNationalId();
            }
        }

        // Build the credit account item
        CreditAccountsResponseDTO.CreditAccountItem creditAccountItem = CreditAccountsResponseDTO.CreditAccountItem.builder()
                .creditType(this.creditType)
                .branchId(this.branchId)
                .creditAccountsId(this.creditAccountsId)
                .createDate(this.createDate)
                .status(this.status)
                .totalLimit(this.totalLimit)
                .utilizedAmount(this.utilizedAmount)
                .availableAmount(this.availableAmount)
                .creditApprovalNo(this.creditApprovalNo)
                .creditApprovalDate(this.creditApprovalDate)
                .statusNameUser(statusNameUser)
                .statusNameBranch(statusNameBranch)
                .build();

        // Build credit type summary item
        CreditAccountsResponseDTO.CreditTypeSummary summaryItem = CreditAccountsResponseDTO.CreditTypeSummary.builder()
                .creditType(this.creditType)
                .totalLimit(this.totalLimit)
                .utilizedAmount(this.utilizedAmount)
                .availableAmount(this.availableAmount)
                .build();

        // Build the full response DTO
        return CreditAccountsResponseDTO.builder()
                .companyId(this.companyId)
                .scfProgramId(this.scfProgramId)
                .companyName(companyName)
                .scfProgramCode(scfProgramCode)
                .nationalId(nationalId)
                .creditAccountsSummary(java.util.Collections.singletonList(summaryItem))
                .creditAccounts(java.util.Collections.singletonList(creditAccountItem))
                .build();
    }
}

