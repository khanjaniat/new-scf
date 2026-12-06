package caspco.ir.scf.service;

import caspco.ir.scf.dto.CompanyType;
import caspco.ir.scf.dto.FinancialRequestAllocationIbanDTO;
import caspco.ir.scf.dto.system.SettlementInquiryRequest;
import caspco.ir.scf.dto.system.SettlementInquiryResponse;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.CreditAccounts;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.ProviderBranch;
import caspco.ir.scf.repository.CompanyRepository;
import caspco.ir.scf.repository.FinancingAllocationsRepository;
import caspco.ir.scf.repository.FinancingRequestsRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SettlementInquiryServiceTest {

    private static final String REQUEST_ID = "req-100";
    private static final String BARAT_CODE = "98765432101234567890";
    private static final String ISSUER_NATIONAL_ID = "10100000000";
    private static final String BRANCH_CODE = "1234";
    private static final BigDecimal ROOT_ID = BigDecimal.valueOf(500);
    private static final BigDecimal BENEFICIARY_COMPANY_ID = BigDecimal.valueOf(200);
    private static final BigDecimal ALLOCATION_ID = BigDecimal.valueOf(300);
    private static final BigDecimal ROOT_CREDIT_TYPE = BigDecimal.ONE;
    private static final BigDecimal ROOT_FINALIZED_STATUS = BigDecimal.valueOf(8);
    /** Non-Parsian IBAN (bank code 017). */
    private static final String NON_PARSIAN_IBAN = "IR620170102680020570312345";
    /** Parsian IBAN (bank code 054). */
    private static final String PARSIAN_IBAN = "IR910540105420101033442606";

    @Mock
    private FinancingRequestsRepository financingRequestsRepository;
    @Mock
    private FinancingAllocationsRepository financingAllocationsRepository;
    @Mock
    private CompanyRepository companyRepository;

    @InjectMocks
    private SettlementInquiryService settlementInquiryService;

    private Validator validator;
    private SettlementInquiryRequest validRequest;
    private FinancingRequests rootRequest;
    private Company issuerCompany;
    private Company beneficiaryCompany;

    @BeforeEach
    void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();

        validRequest = SettlementInquiryRequest.builder()
                .requestId(REQUEST_ID)
                .baratCode(BARAT_CODE)
                .issuerNationalId(ISSUER_NATIONAL_ID)
                .branchCode(BRANCH_CODE)
                .channel("LOTUS")
                .purpose("SETTLEMENT")
                .build();

        issuerCompany = Company.builder()
                .companyId(BigDecimal.valueOf(100))
                .nationalId(ISSUER_NATIONAL_ID)
                .name("Issuer Co")
                .companyType(CompanyType.LEGAL)
                .build();

        beneficiaryCompany = Company.builder()
                .companyId(BENEFICIARY_COMPANY_ID)
                .nationalId("20200000000")
                .name("Beneficiary Co")
                .companyType(CompanyType.LEGAL)
                .build();

        rootRequest = FinancingRequests.builder()
                .financingRequestsId(ROOT_ID)
                .sepamBaratNumber(BARAT_CODE)
                .approvedAmount(new BigDecimal("1500000000"))
                .approvedDueDate("2026-12-01")
                .status(ROOT_FINALIZED_STATUS)
                .creditType(ROOT_CREDIT_TYPE)
                .creditAccounts(CreditAccounts.builder()
                        .company(issuerCompany)
                        .build())
                .providerBranch(ProviderBranch.builder()
                        .branchCode(BRANCH_CODE)
                        .build())
                .build();
    }

    @Test
    void inquiry_happyPath_returnsEligibleResponseWithBeneficiaries() {
        FinancialRequestAllocationIbanDTO allocation = FinancialRequestAllocationIbanDTO.builder()
                .financingAllocationsId(ALLOCATION_ID)
                .financingRequestsId(ROOT_ID)
                .beneficiaryCompanyId(BENEFICIARY_COMPANY_ID)
                .beneficiaryCompanyName("Beneficiary Co")
                .iban(NON_PARSIAN_IBAN)
                .remainingAmount(new BigDecimal("500000000"))
                .build();

        when(financingRequestsRepository.findBySepamBaratNumberAndCreditTypeAndStatus(
                BARAT_CODE, ROOT_CREDIT_TYPE, ROOT_FINALIZED_STATUS))
                .thenReturn(Optional.of(rootRequest));
        when(financingAllocationsRepository.findActiveAllocationIbanRowsByRootFinancingRequestId(ROOT_ID))
                .thenReturn(List.of(allocation));
        when(companyRepository.findAllById(any())).thenReturn(List.of(beneficiaryCompany));
        when(financingRequestsRepository.findAllById(any())).thenReturn(List.of(rootRequest));
        when(financingRequestsRepository
                .findFirstByParentFinancingRequestsIdAndBeneficiaryCompanyIdAndCreditTypeAndStatusInOrderByCreatedDateDesc(
                        eq(ROOT_ID), eq(BENEFICIARY_COMPANY_ID), eq(BigDecimal.valueOf(4)), any()))
                .thenReturn(Optional.of(FinancingRequests.builder()
                        .sepamBaratNumber("TRANSFER-CODE-1")
                        .build()));
        when(financingRequestsRepository
                .findFirstByParentFinancingRequestsIdAndBeneficiaryCompanyIdAndCreditTypeAndStatusInOrderByCreatedDateDesc(
                        eq(ROOT_ID), eq(BENEFICIARY_COMPANY_ID), eq(BigDecimal.valueOf(5)), any()))
                .thenReturn(Optional.empty());

        SettlementInquiryResponse response = settlementInquiryService.inquiry(validRequest);

        assertThat(response.getRequestId()).isEqualTo(REQUEST_ID);
        assertThat(response.isEligibleForSettlement()).isTrue();
        assertThat(response.getRejectionReasons()).isNull();
        assertThat(response.getBarat()).isNotNull();
        assertThat(response.getBarat().getBaratCode()).isEqualTo(BARAT_CODE);
        assertThat(response.getBarat().getAmountRial()).isEqualTo("1500000000");
        assertThat(response.getBarat().getRemainingAmountRial()).isEqualTo("500000000");
        assertThat(response.getBarat().getDueDate()).isEqualTo("2026-12-01");
        assertThat(response.getBarat().getStatus()).isEqualTo("F");
        assertThat(response.getBarat().getIssuer().getNationalId()).isEqualTo(ISSUER_NATIONAL_ID);
        assertThat(response.getBarat().getIssuer().getCustomerType()).isEqualTo("LEGAL");
        assertThat(response.getBeneficiaries()).hasSize(1);
        assertThat(response.getBeneficiaries().get(0).getBeneficiaryId()).isEqualTo("300");
        assertThat(response.getBeneficiaries().get(0).getAmountRial()).isEqualTo("500000000");
        assertThat(response.getBeneficiaries().get(0).getTransferCode()).isEqualTo("TRANSFER-CODE-1");
        assertThat(response.getBeneficiaries().get(0).getDiscountCode()).isNull();
        assertThat(response.getBeneficiaries().get(0).isParsianBank()).isFalse();
    }

    @Test
    void inquiry_happyPath_marksParsianBankWhenIbanBankCodeIs054() {
        FinancialRequestAllocationIbanDTO allocation = FinancialRequestAllocationIbanDTO.builder()
                .financingAllocationsId(ALLOCATION_ID)
                .financingRequestsId(ROOT_ID)
                .beneficiaryCompanyId(BENEFICIARY_COMPANY_ID)
                .beneficiaryCompanyName("Beneficiary Co")
                .iban(PARSIAN_IBAN)
                .remainingAmount(new BigDecimal("1000000"))
                .build();

        when(financingRequestsRepository.findBySepamBaratNumberAndCreditTypeAndStatus(
                BARAT_CODE, ROOT_CREDIT_TYPE, ROOT_FINALIZED_STATUS))
                .thenReturn(Optional.of(rootRequest));
        when(financingAllocationsRepository.findActiveAllocationIbanRowsByRootFinancingRequestId(ROOT_ID))
                .thenReturn(List.of(allocation));
        when(companyRepository.findAllById(any())).thenReturn(List.of(beneficiaryCompany));
        when(financingRequestsRepository.findAllById(any())).thenReturn(List.of(rootRequest));
        when(financingRequestsRepository
                .findFirstByParentFinancingRequestsIdAndBeneficiaryCompanyIdAndCreditTypeAndStatusInOrderByCreatedDateDesc(
                        any(), any(), any(), any()))
                .thenReturn(Optional.empty());

        SettlementInquiryResponse response = settlementInquiryService.inquiry(validRequest);

        assertThat(response.isEligibleForSettlement()).isTrue();
        assertThat(response.getBeneficiaries().get(0).isParsianBank()).isTrue();
    }

    @Test
    void inquiry_whenBaratNotFound_returnsBaratNotFoundRejection() {
        when(financingRequestsRepository.findBySepamBaratNumberAndCreditTypeAndStatus(
                BARAT_CODE, ROOT_CREDIT_TYPE, ROOT_FINALIZED_STATUS))
                .thenReturn(Optional.empty());

        SettlementInquiryResponse response = settlementInquiryService.inquiry(validRequest);

        assertThat(response.isEligibleForSettlement()).isFalse();
        assertThat(response.getRejectionReasons()).containsExactly("BARAT_NOT_FOUND");
        assertThat(response.getBarat()).isNull();
        assertThat(response.getBeneficiaries()).isNull();
        verify(financingAllocationsRepository, never())
                .findActiveAllocationIbanRowsByRootFinancingRequestId(any());
    }

    @Test
    void inquiry_whenIssuerNationalIdMismatch_returnsRejection() {
        validRequest.setIssuerNationalId("99999999999");
        when(financingRequestsRepository.findBySepamBaratNumberAndCreditTypeAndStatus(
                BARAT_CODE, ROOT_CREDIT_TYPE, ROOT_FINALIZED_STATUS))
                .thenReturn(Optional.of(rootRequest));
        when(financingAllocationsRepository.findActiveAllocationIbanRowsByRootFinancingRequestId(ROOT_ID))
                .thenReturn(List.of(sampleAllocation()));

        SettlementInquiryResponse response = settlementInquiryService.inquiry(validRequest);

        assertThat(response.isEligibleForSettlement()).isFalse();
        assertThat(response.getRejectionReasons()).contains("ISSUER_NATIONAL_ID_MISMATCH");
        assertThat(response.getBarat()).isNull();
        assertThat(response.getBeneficiaries()).isNull();
        verify(companyRepository, never()).findAllById(any());
    }

    @Test
    void inquiry_whenNoActiveAllocations_returnsRejection() {
        when(financingRequestsRepository.findBySepamBaratNumberAndCreditTypeAndStatus(
                BARAT_CODE, ROOT_CREDIT_TYPE, ROOT_FINALIZED_STATUS))
                .thenReturn(Optional.of(rootRequest));
        when(financingAllocationsRepository.findActiveAllocationIbanRowsByRootFinancingRequestId(ROOT_ID))
                .thenReturn(List.of());

        SettlementInquiryResponse response = settlementInquiryService.inquiry(validRequest);

        assertThat(response.isEligibleForSettlement()).isFalse();
        assertThat(response.getRejectionReasons()).containsExactly("NO_ACTIVE_ALLOCATIONS");
        assertThat(response.getBarat()).isNull();
        assertThat(response.getBeneficiaries()).isNull();
        verify(companyRepository, never()).findAllById(any());
    }

    @Test
    void inquiry_whenBranchCodeMismatch_returnsRejection() {
        validRequest.setBranchCode("9999");
        when(financingRequestsRepository.findBySepamBaratNumberAndCreditTypeAndStatus(
                BARAT_CODE, ROOT_CREDIT_TYPE, ROOT_FINALIZED_STATUS))
                .thenReturn(Optional.of(rootRequest));
        when(financingAllocationsRepository.findActiveAllocationIbanRowsByRootFinancingRequestId(ROOT_ID))
                .thenReturn(List.of(sampleAllocation()));

        SettlementInquiryResponse response = settlementInquiryService.inquiry(validRequest);

        assertThat(response.isEligibleForSettlement()).isFalse();
        assertThat(response.getRejectionReasons()).contains("BRANCH_CODE_MISMATCH");
        assertThat(response.getBarat()).isNull();
        assertThat(response.getBeneficiaries()).isNull();
        verify(companyRepository, never()).findAllById(any());
    }

    @Test
    void request_withInvalidChannel_failsValidation() {
        SettlementInquiryRequest request = SettlementInquiryRequest.builder()
                .requestId(REQUEST_ID)
                .baratCode(BARAT_CODE)
                .issuerNationalId(ISSUER_NATIONAL_ID)
                .branchCode(BRANCH_CODE)
                .channel("OTHER")
                .purpose("SETTLEMENT")
                .build();

        Set<ConstraintViolation<SettlementInquiryRequest>> violations = validator.validate(request);

        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("channel"));
    }

    @Test
    void request_withInvalidPurpose_failsValidation() {
        SettlementInquiryRequest request = SettlementInquiryRequest.builder()
                .requestId(REQUEST_ID)
                .baratCode(BARAT_CODE)
                .issuerNationalId(ISSUER_NATIONAL_ID)
                .branchCode(BRANCH_CODE)
                .channel("LOTUS")
                .purpose("OTHER")
                .build();

        Set<ConstraintViolation<SettlementInquiryRequest>> violations = validator.validate(request);

        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("purpose"));
    }

    private FinancialRequestAllocationIbanDTO sampleAllocation() {
        return FinancialRequestAllocationIbanDTO.builder()
                .financingAllocationsId(ALLOCATION_ID)
                .financingRequestsId(ROOT_ID)
                .beneficiaryCompanyId(BENEFICIARY_COMPANY_ID)
                .beneficiaryCompanyName("Beneficiary Co")
                .iban(NON_PARSIAN_IBAN)
                .remainingAmount(new BigDecimal("500000000"))
                .build();
    }
}
