package caspco.ir.scf.model;

import caspco.ir.scf.dto.type.IssuanceDeadlineAccepted;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.sql.Blob;
import java.time.LocalDateTime;
import java.util.Date;

@Entity
@Table(name = "FINANCING_REQUESTS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancingRequests {

    @Id
    @Column(name = "FINANCING_REQUESTS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "financing_requests_seq")
    @SequenceGenerator(name = "financing_requests_seq", sequenceName = "FINANCING_REQUESTS_SEQ", allocationSize = 1)
    private BigDecimal financingRequestsId;

    @Column(name = "CREDIT_ACCOUNTS_ID", insertable = false, updatable = false)
    private BigDecimal creditAccountsId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CREDIT_ACCOUNTS_ID", referencedColumnName = "CREDIT_ACCOUNTS_ID")
    @JsonIgnore
    private CreditAccounts creditAccounts;

    @Column(name = "BENEFICIARY_COMPANY_ID", insertable = false, updatable = false)
    private BigDecimal beneficiaryCompanyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "BENEFICIARY_COMPANY_ID", referencedColumnName = "COMPANY_ID")
    @JsonIgnore
    private Company beneficiaryCompany;


    @OneToOne(mappedBy = "financingRequests", fetch = FetchType.LAZY)
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private WorkflowState workflowState;

    @Column(name = "PROVIDER_COMPANY_ID", insertable = false, updatable = false)
    private BigDecimal providerCompanyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PROVIDER_COMPANY_ID", referencedColumnName = "COMPANY_ID")
    @JsonIgnore
    private Company providerCompany;


    @Column(name = "REQUESTED_AMOUNT", precision = 20, scale = 2)
    private BigDecimal requestedAmount;

    @Column(name = "REQUESTED_DUE_DATE")
    private Date requestedDueDate;

    @Column(name = "STATUS")
    private BigDecimal status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STATUS", referencedColumnName = "FINANCING_REQUESTS_STATUS_ID", insertable = false, updatable = false)
    @JsonIgnore
    private FinancingRequestsStatus financingRequestsStatus;

    @Column(name = "CREDIT_TYPE")
    private BigDecimal creditType;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "CREDIT_TYPE", referencedColumnName = "CREDIT_TYPE_ID", insertable = false, updatable = false)
    private CreditType creditTypeEntity;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createdDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @Column(name = "APPROVED_AMOUNT", precision = 20, scale = 2)
    private BigDecimal approvedAmount;

    @Column(name = "APPROVED_DUE_DATE")
    private String approvedDueDate;

    @Column(name = "SEPAM_BARAT_NUMBER", length = 20)
    private String sepamBaratNumber;


    @Column(name = "ORDER_NAME", length = 200)
    private String orderName;


    @Column(name = "PARENT_FINANCING_REQUESTS_ID", precision = 20)
    private BigDecimal parentFinancingRequestsId;

    @Column(name = "ROOT_PARENT_FINANCING_REQUESTS_ID", precision = 20)
    private BigDecimal rootParentFinancingRequestsId;


    @Column(name = "TRANSFER_TYPE")
    private String transferType;


    @Column(name = "CORE_DOC_NO")
    private String coreDocNo;


    @Column(name = "CORE_GRANTEE_FEE")
    private String coreGranteeFee;


    @Column(name = "BRANCH_ID", length = 6)
    private BigDecimal branchId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "BRANCH_ID", referencedColumnName = "PROVIDER_BRANCH_ID", insertable = false, updatable = false)
    @JsonIgnore
    private ProviderBranch providerBranch;


    @Column(name = "SAMAT_INQUIRY", length = 3)
    private BigDecimal beneficiarySamatInquiry;

    @Column(name = "SAMCHECK_INQUIRY", length = 3)
    private BigDecimal beneficiarySamcheckInquiry;

//    @Column(name = "BUYER_SAMAT_INQUIRY", length = 3)
//    private BigDecimal buyerSamatInquiry;

//    @Column(name = "BUYER_SAMCHECK_INQUIRY", length = 3)
//    private BigDecimal buyerSamcheckInquiry;

    @Column(name = "TAX_INQUIRY_COMPLETE", length = 3)
    private BigDecimal taxInquiryComplete;


    @Column(name = "SAMAT_INQUIRY_COUNT", length = 3)
    private BigDecimal beneficiarySamatInquiryCount;

    @Column(name = "SAMCHECK_INQUIRY_COUNT", length = 3)
    private BigDecimal beneficiarySamcheckInquiryCount;


//    @Column(name = "BUYER_SAMAT_INQUIRY_COUNT", length = 3)
//    private BigDecimal buyerSamatInquiryCount;

//    @Column(name = "BUYER_SAMCHECK_INQUIRY_COUNT", length = 3)
//    private BigDecimal buyerSamcheckInquiryCount;


    @Column(name = "AMOUNT_PER_ASSET", precision = 20, scale = 0)
    private BigDecimal amountPerAsset;

//    @Lob
//    @Column(name = "AUTHORIZATION_TO_WITHDRAW")
//    private Blob authorizationToWithdraw;



    @Column(name = "PROVIDER_IBAN_ID")
    private BigDecimal providerIbanId;


    @Column(name = "BENEFICIARY_IBAN_ID")
    private BigDecimal beneficiaryIbanId;

    @Column(name = "BUYER_IBAN_ID")
    private BigDecimal buyerIbanId;

    @Column(name = "DEADLINE_ACCEPTED")
    private IssuanceDeadlineAccepted issuanceDeadlineAccepted;

    @PrePersist
    protected void onCreate() {
        if (createdDate == null) {
            createdDate = LocalDateTime.now();
        }
        if (modifyDate == null) {
            modifyDate = LocalDateTime.now();
        }
    }


    @PreUpdate
    protected void onUpdate() {
        modifyDate = LocalDateTime.now();
    }
}

