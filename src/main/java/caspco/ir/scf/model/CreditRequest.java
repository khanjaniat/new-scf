package caspco.ir.scf.model;

import caspco.ir.scf.dto.CreditRequestResponseDTO;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.sql.Blob;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

@Entity
@Table(name = "CREDIT_REQUEST")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditRequest {

    @Id
    @Column(name = "CREDIT_REQUEST_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "credit_request_seq")
    @SequenceGenerator(name = "credit_request_seq", sequenceName = "CREDIT_REQUEST_SEQ", allocationSize = 1)
    private BigDecimal creditRequestId;

    @Column(name = "SCF_PROGRAM_ID", insertable = false, updatable = false)
    private BigDecimal scfProgramId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SCF_PROGRAM_ID", referencedColumnName = "SCF_PROGRAMS_ID")
    @ToString.Exclude
    @JsonIgnore
    private ScfPrograms scfProgram;

    @Column(name = "COMPANY_ID")
    private BigDecimal companyId;

    @Column(name = "TOTAL_LIMIT", precision = 20)
    private BigDecimal totalLimit;

    @Column(name = "UTILIZED_AMOUNT", precision = 20)
    private BigDecimal utilizedAmount;

    @Column(name = "AVAILABLE_AMOUNT", length = 20)
    private BigDecimal availableAmount;

    @Column(name = "STATUS")
    private BigDecimal status;

    @Column(name = "CREDIT_REQUEST_TYPE")
    private BigDecimal creditRequestType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STATUS", referencedColumnName = "CREDIT_ACCOUNTS_STATUS_ID", insertable = false, updatable = false)
    @ToString.Exclude
    private CreditRequestStatus creditRequestStatus;

    @Column(name = "BRANCH_ID", length = 6)
    private BigDecimal branchId;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE", precision = 38, scale = 0)
    private LocalDateTime modifyDate;

    @Column(name = "CREDIT_TYPE")
    private BigDecimal creditType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CREDIT_TYPE", referencedColumnName = "CREDIT_TYPE_ID", insertable = false, updatable = false)
    private CreditType creditTypeEntity;


    @Column(name = "MESSAGE", length = 500)
    private String message;

    @Column(name = "REQUEST_AMOUNT", precision = 20, scale = 0)
    private BigDecimal requestAmount;

    @Column(name = "USER_REQUEST_AMOUNT", precision = 20, scale = 0)
    private BigDecimal userRequestAmount;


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


    @Column(name = "SAMAT_INQUIRY_COUNT", precision = 3)
    private BigDecimal samatInquiryCount;


    @Column(name = "SAMCHECK_INQUIRY_COUNT", precision = 3)
    private BigDecimal samcheckInquiryCount;

    @Column(name = "SAMAT_INQUIRY", precision = 3)
    private BigDecimal samatInquiry;

    @Column(name = "SAMCHECK_INQUIRY", precision = 3)
    private BigDecimal samcheckInquiry;


    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
    }


    public CreditRequestResponseDTO toCreditRequestResponseDTO() {
        String companyName = null;
        String scfProgramCode = null;
        String nationalId = null;
        String creditRequestTypename = "نامشخص";

        if (this.scfProgram != null) {
            scfProgramCode = this.scfProgram.getProgramCode();

            // Get company name and nationalId from scfProgram's company relationship
            if (this.scfProgram.getCompany() != null) {
                companyName = this.scfProgram.getCompany().getName();
                nationalId = this.scfProgram.getCompany().getNationalId();
            }
        }


        if (this.creditRequestType.intValue() == 1) {
            creditRequestTypename = "صدور اولیه";
        } else if (this.creditRequestType.intValue() == 2) {
            creditRequestTypename = "افزایش حد اعتباری";
        } else if (this.creditRequestType.intValue() == 3) {
            creditRequestTypename = "تمدید مصوبه اعتباری";
        }


        return CreditRequestResponseDTO.builder()
                .creditType(this.creditType)
                .requestAmount(this.requestAmount)
                .userRequestAmount(this.userRequestAmount)
                .branchId(this.branchId)
                .creditRequestId(this.creditRequestId)
                .createDate(this.createDate)
//                .approvalDate(this.creditApprovalDate)
//                .startDate(this.startDate)
//                .endDate(this.endDate)
                .companyId(this.companyId)
                .scfProgramId(this.scfProgramId)
                .companyName(companyName)
                .scfProgramCode(scfProgramCode)
                .nationalId(nationalId)
                .status(this.creditRequestStatus.getCreditAccountsStatusId())
                .statusNameUser(this.creditRequestStatus.getCreditAccountsStatusName())
                .statusNameBranch(this.creditRequestStatus.getCreditAccountsStatusBname())
                .creditRequestType(this.creditRequestType)
                .creditRequestTypeName(creditRequestTypename)
                .creditTypeName(this.creditTypeEntity.getName())
                .creditType(this.creditTypeEntity.getCreditTypeId())
                .rejectMessage(this.getMessage())
                .samatInquiry(this.getSamatInquiry())
                .samcheckInquiryCount(this.getSamatInquiryCount())
                .samcheckInquiry(this.getSamcheckInquiry())
                .samcheckInquiryCount(this.getSamcheckInquiryCount())
                .build();
    }
}

