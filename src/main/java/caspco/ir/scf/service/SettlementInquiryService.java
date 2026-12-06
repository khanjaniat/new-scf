package caspco.ir.scf.service;

import caspco.ir.scf.dto.FinancialRequestAllocationIbanDTO;
import caspco.ir.scf.dto.system.DiscountInquiryRequest;
import caspco.ir.scf.dto.system.DiscountInquiryResponse;
import caspco.ir.scf.dto.system.DiscountInquiryRowDTO;
import caspco.ir.scf.dto.system.SettlementInquiryRequest;
import caspco.ir.scf.dto.system.SettlementInquiryResponse;
import caspco.ir.scf.dto.system.SettlementInquiryResponse.BaratInfo;
import caspco.ir.scf.dto.system.SettlementInquiryResponse.BeneficiaryInfo;
import caspco.ir.scf.dto.system.SettlementInquiryResponse.IssuerInfo;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.CreditAccounts;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.ProviderBranch;
import caspco.ir.scf.repository.CompanyRepository;
import caspco.ir.scf.repository.FinancingAllocationsRepository;
import caspco.ir.scf.repository.FinancingRequestsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SettlementInquiryService {

    private static final BigDecimal ROOT_CREDIT_TYPE = BigDecimal.ONE;
    private static final BigDecimal ROOT_FINALIZED_STATUS = BigDecimal.valueOf(8);
    private static final BigDecimal TRANSFER_CREDIT_TYPE = BigDecimal.valueOf(4);
    private static final BigDecimal DISCOUNT_CREDIT_TYPE = BigDecimal.valueOf(5);
    private static final List<BigDecimal> FINALIZED_CHILD_STATUSES =
            List.of(BigDecimal.valueOf(3), BigDecimal.valueOf(8), BigDecimal.valueOf(9));
    private static final String BARAT_STATUS_FINALIZED = "F";
    /** Iranian IBAN bank code for Parsian (IR + 2 check digits + 054 + ...). */
    private static final String PARSIAN_IBAN_BANK_CODE = "054";
    private static final ZoneId TEHRAN_ZONE = ZoneId.of("Asia/Tehran");

    private static final String REJECTION_BARAT_NOT_FOUND = "BARAT_NOT_FOUND";
    private static final String REJECTION_ISSUER_NATIONAL_ID_MISMATCH = "ISSUER_NATIONAL_ID_MISMATCH";
    private static final String REJECTION_BRANCH_CODE_MISMATCH = "BRANCH_CODE_MISMATCH";
    private static final String REJECTION_NO_ACTIVE_ALLOCATIONS = "NO_ACTIVE_ALLOCATIONS";

    private final FinancingRequestsRepository financingRequestsRepository;
    private final FinancingAllocationsRepository financingAllocationsRepository;
    private final CompanyRepository companyRepository;

    @Transactional(readOnly = true)
    public DiscountInquiryResponse discountInquiry(DiscountInquiryRequest request) {
//        BigDecimal cif = parseOptionalCif(request.getCif());
        BigDecimal cif = null;
        List<DiscountInquiryRowDTO> rows = financingRequestsRepository
                .findDiscountInquiryRows(request.getBaratDiscountCode(), cif);

        DiscountInquiryRowDTO record = rows.isEmpty() ? null : rows.get(0);

        return DiscountInquiryResponse.builder()
                .baratDiscountCode(request.getBaratDiscountCode())
                .found(record != null)
                .record(record)
                .build();
    }

    @Transactional(readOnly = true)
    public SettlementInquiryResponse inquiry(SettlementInquiryRequest request) {
        List<String> rejectionReasons = new ArrayList<>();
        OffsetDateTime generatedAt = OffsetDateTime.now(TEHRAN_ZONE);

        Optional<FinancingRequests> rootRequestOpt = financingRequestsRepository
                .findBySepamBaratNumberAndCreditTypeAndStatus(
                        request.getBaratCode(), ROOT_CREDIT_TYPE, ROOT_FINALIZED_STATUS);

        if (rootRequestOpt.isEmpty()) {
            rejectionReasons.add(REJECTION_BARAT_NOT_FOUND);
            return rejectedResponse(request.getRequestId(), generatedAt, rejectionReasons);
        }

        FinancingRequests rootRequest = rootRequestOpt.get();

        String issuerNationalId = resolveIssuerNationalId(rootRequest);
        if (issuerNationalId == null || !issuerNationalId.equals(request.getIssuerNationalId())) {
            rejectionReasons.add(REJECTION_ISSUER_NATIONAL_ID_MISMATCH);
        }

        String branchCode = resolveBranchCode(rootRequest);
        if (branchCode == null || !branchCode.equals(request.getBranchCode())) {
            rejectionReasons.add(REJECTION_BRANCH_CODE_MISMATCH);
        }

        BigDecimal rootId = rootRequest.getFinancingRequestsId();
        List<FinancialRequestAllocationIbanDTO> allocationRows =
                financingAllocationsRepository.findActiveAllocationIbanRowsByRootFinancingRequestId(rootId);

        if (allocationRows.isEmpty()) {
            rejectionReasons.add(REJECTION_NO_ACTIVE_ALLOCATIONS);
        }

        if (!rejectionReasons.isEmpty()) {
            return rejectedResponse(request.getRequestId(), generatedAt, rejectionReasons);
        }

        Map<BigDecimal, Company> companiesById = loadBeneficiaryCompanies(allocationRows);
        Map<BigDecimal, FinancingRequests> financingRequestsById = loadAllocationFinancingRequests(allocationRows);

        BigDecimal remainingTotal = allocationRows.stream()
                .map(FinancialRequestAllocationIbanDTO::getRemainingAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BaratInfo baratInfo = mapBaratInfo(rootRequest, remainingTotal);
        List<BeneficiaryInfo> beneficiaries = allocationRows.stream()
                .map(row -> mapBeneficiaryInfo(row, companiesById, financingRequestsById, rootId))
                .toList();

        return SettlementInquiryResponse.builder()
                .requestId(request.getRequestId())
                .generatedAt(generatedAt)
                .barat(baratInfo)
                .beneficiaries(beneficiaries)
                .eligibleForSettlement(true)
                .build();
    }

    private SettlementInquiryResponse rejectedResponse(
            String requestId,
            OffsetDateTime generatedAt,
            List<String> rejectionReasons) {
        return SettlementInquiryResponse.builder()
                .requestId(requestId)
                .generatedAt(generatedAt)
                .eligibleForSettlement(false)
                .rejectionReasons(rejectionReasons)
                .build();
    }

    private Map<BigDecimal, Company> loadBeneficiaryCompanies(List<FinancialRequestAllocationIbanDTO> allocationRows) {
        Set<BigDecimal> companyIds = allocationRows.stream()
                .map(FinancialRequestAllocationIbanDTO::getBeneficiaryCompanyId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (companyIds.isEmpty()) {
            return Map.of();
        }

        return companyRepository.findAllById(companyIds).stream()
                .collect(Collectors.toMap(Company::getCompanyId, Function.identity()));
    }

    private Map<BigDecimal, FinancingRequests> loadAllocationFinancingRequests(
            List<FinancialRequestAllocationIbanDTO> allocationRows) {
        Set<BigDecimal> financingRequestIds = allocationRows.stream()
                .map(FinancialRequestAllocationIbanDTO::getFinancingRequestsId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (financingRequestIds.isEmpty()) {
            return Map.of();
        }

        return financingRequestsRepository.findAllById(financingRequestIds).stream()
                .collect(Collectors.toMap(FinancingRequests::getFinancingRequestsId, Function.identity()));
    }

    private BaratInfo mapBaratInfo(FinancingRequests rootRequest, BigDecimal remainingTotal) {
        Company issuerCompany = Optional.ofNullable(rootRequest.getCreditAccounts())
                .map(CreditAccounts::getCompany)
                .orElse(null);

        IssuerInfo issuer = IssuerInfo.builder()
                .customerType(issuerCompany != null && issuerCompany.getCompanyType() != null
                        ? issuerCompany.getCompanyType().name()
                        : null)
                .nationalId(issuerCompany != null ? issuerCompany.getNationalId() : null)
                .name(issuerCompany != null ? issuerCompany.getName() : null)
                .build();

        return BaratInfo.builder()
                .baratCode(rootRequest.getSepamBaratNumber())
                .amountRial(toRialString(rootRequest.getApprovedAmount()))
                .remainingAmountRial(toRialString(remainingTotal))
                .dueDate(rootRequest.getApprovedDueDate())
                .status(BARAT_STATUS_FINALIZED)
                .issuer(issuer)
                .build();
    }

    private BeneficiaryInfo mapBeneficiaryInfo(
            FinancialRequestAllocationIbanDTO allocationRow,
            Map<BigDecimal, Company> companiesById,
            Map<BigDecimal, FinancingRequests> financingRequestsById,
            BigDecimal rootId) {
        Company beneficiaryCompany = companiesById.get(allocationRow.getBeneficiaryCompanyId());
        String iban = allocationRow.getIban();
        FinancingRequests allocationFr = financingRequestsById.get(allocationRow.getFinancingRequestsId());

        return BeneficiaryInfo.builder()
                .beneficiaryId(allocationRow.getFinancingAllocationsId() != null
                        ? allocationRow.getFinancingAllocationsId().toPlainString()
                        : null)
                .customerType(beneficiaryCompany != null && beneficiaryCompany.getCompanyType() != null
                        ? beneficiaryCompany.getCompanyType().name()
                        : null)
                .nationalId(beneficiaryCompany != null ? beneficiaryCompany.getNationalId() : null)
                .fullName(allocationRow.getBeneficiaryCompanyName())
                .iban(iban)
                .amountRial(toRialString(allocationRow.getRemainingAmount()))
                .transferCode(resolveSepamBaratNumber(
                        allocationFr, allocationRow, rootId, TRANSFER_CREDIT_TYPE))
                .discountCode(resolveSepamBaratNumber(
                        allocationFr, allocationRow, rootId, DISCOUNT_CREDIT_TYPE))
                .isParsianBank(isParsianBank(iban))
                .build();
    }



    private String resolveSepamBaratNumber(
            FinancingRequests allocationFr,
            FinancialRequestAllocationIbanDTO allocationRow,
            BigDecimal rootId,
            BigDecimal creditType) {
        if (allocationFr != null
                && creditType.equals(allocationFr.getCreditType())
                && allocationFr.getSepamBaratNumber() != null) {
            return allocationFr.getSepamBaratNumber();
        }

        BigDecimal parentId = allocationRow.getFinancingRequestsId() != null
                ? allocationRow.getFinancingRequestsId()
                : rootId;

        return financingRequestsRepository
                .findFirstByParentFinancingRequestsIdAndBeneficiaryCompanyIdAndCreditTypeAndStatusInOrderByCreatedDateDesc(
                        parentId,
                        allocationRow.getBeneficiaryCompanyId(),
                        creditType,
                        FINALIZED_CHILD_STATUSES)
                .map(FinancingRequests::getSepamBaratNumber)
                .orElse(null);
    }

    private String resolveIssuerNationalId(FinancingRequests rootRequest) {
        return Optional.ofNullable(rootRequest.getCreditAccounts())
                .map(CreditAccounts::getCompany)
                .map(Company::getNationalId)
                .orElse(null);
    }

    private String resolveBranchCode(FinancingRequests rootRequest) {
        return Optional.ofNullable(rootRequest.getProviderBranch())
                .map(ProviderBranch::getBranchCode)
                .orElse(null);
    }

    private static BigDecimal parseOptionalCif(String cif) {
        if (cif == null || cif.isBlank()) {
            return null;
        }
        return new BigDecimal(cif.trim());
    }

    private static String toRialString(BigDecimal amount) {
        if (amount == null) {
            return null;
        }
        return amount.stripTrailingZeros().toPlainString();
    }

    private static boolean isParsianBank(String iban) {
        if (iban == null || iban.length() < 7) {
            return false;
        }
        // IR + 2 check digits + 3-digit bank code
        return PARSIAN_IBAN_BANK_CODE.equals(iban.substring(4, 7));
    }
}
