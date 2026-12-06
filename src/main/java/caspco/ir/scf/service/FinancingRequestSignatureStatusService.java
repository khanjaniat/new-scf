package caspco.ir.scf.service;

import caspco.ir.scf.dto.CompanySignatureContractSignDTO;
import caspco.ir.scf.dto.ContractSignConditionGroupDTO;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;

import static caspco.ir.scf.exception.ExceptionLog.fmt;

import caspco.ir.scf.model.*;
import caspco.ir.scf.repository.CompanyRepository;
import caspco.ir.scf.repository.CompanySignatureRepository;
import caspco.ir.scf.repository.FinancingRequestsDocRepository;
import caspco.ir.scf.repository.FinancingRequestsDocSignRepository;
import caspco.ir.scf.repository.FinancingRequestsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FinancingRequestSignatureStatusService {

    private static final BigDecimal DOC_ENABLED = BigDecimal.ONE;

    private final FinancingRequestsRepository financingRequestsRepository;
    private final FinancingRequestsDocRepository financingRequestsDocRepository;
    private final FinancingRequestsDocSignRepository financingRequestsDocSignRepository;
    private final CompanySignatureRepository companySignatureRepository;
    private final CompanyRepository companyRepository;


    @Transactional(readOnly = true)
    public List<ContractSignConditionGroupDTO> listContractSignStatusGroup(
            BigDecimal financingRequestsId,
            BigDecimal buyerCompanyId) {


        if (financingRequestsId == null || buyerCompanyId == null) {
            throw new BaseException(ErrorCode.REQUEST_NOT_VALID.getMessage(), ErrorCode.REQUEST_NOT_VALID.getCode(),
                    fmt("listContractSignStatusGroupedByCondition financingRequestsId=%s buyerCompanyId=%s",
                            financingRequestsId, buyerCompanyId));
        }

        Optional<FinancingRequests> financingRequestsById = financingRequestsRepository.findById(financingRequestsId);


        if (!financingRequestsById.isPresent()) {
            throw new BaseException("درخواست مالی یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("listContractSignStatusGroupedByCondition financingRequestsId=%s buyerCompanyId=%s",
                            financingRequestsId, buyerCompanyId));
        }

        FinancingRequests financingRequests = financingRequestsById.get();

        List<ContractSignConditionGroupDTO> byCondition;

        if (financingRequests.getCreditType().compareTo(BigDecimal.ONE) == 0 ||
                financingRequests.getCreditType().compareTo(BigDecimal.valueOf(4)) == 0) {
            log.error("log  for  sodor va  enteghalllllllllllllll................................");
            byCondition =
                    listContractSignStatusGroupedByCondition(financingRequestsId, buyerCompanyId);
        } else {
            log.error("log  for  sodor va  tanzillllllllllllll................................");
            byCondition =
                    listContractDiscountSignStatusGroupedByCondition(financingRequestsId,
                            financingRequests.getBeneficiaryCompanyId());
        }

        String companyNationalId = companyRepository.findById(buyerCompanyId)
                .map(Company::getNationalId)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .orElse(null);

        Map<String, CompanySignatureContractSignDTO> distinctByNationalCode = new LinkedHashMap<>();
        for (ContractSignConditionGroupDTO group : byCondition) {
            if (group.getSigners() == null) {
                continue;
            }
            for (CompanySignatureContractSignDTO signer : group.getSigners()) {
                String key = distinctSignerDedupeKey(signer);
                distinctByNationalCode.merge(key, signer, FinancingRequestSignatureStatusService::mergeSignerDtosSamePerson);
            }
        }

        List<CompanySignatureContractSignDTO> ordered = distinctByNationalCode.values().stream()
                .map(dto -> {
                    boolean first = companyNationalId != null
                            && dto.getNationalCode() != null
                            && companyNationalId.equals(dto.getNationalCode().trim());
                    return dto.toBuilder().isFirst(first).build();
                })
                .sorted(Comparator
                        .comparing(CompanySignatureContractSignDTO::isFirst).reversed()
                        .thenComparing(s -> s.getNationalCode() == null ? "" : s.getNationalCode().trim()))
                .collect(Collectors.toList());

        return Collections.singletonList(ContractSignConditionGroupDTO.builder()
                .conditionId(null)
                .financingRequestsDocId(null)
                .signers(ordered)
                .build());
    }


    private static String distinctSignerDedupeKey(CompanySignatureContractSignDTO s) {
        if (s.getNationalCode() != null && !s.getNationalCode().isBlank()) {
            return s.getNationalCode().trim();
        }
        if (s.getCompanySignatureId() != null) {
            return "__NO_NATIONAL_CODE__" + s.getCompanySignatureId();
        }
        return "__UNKNOWN_SIGNER__";
    }


    private static CompanySignatureContractSignDTO mergeSignerDtosSamePerson(
            CompanySignatureContractSignDTO a,
            CompanySignatureContractSignDTO b) {
        CompanySignatureContractSignDTO base = a.getCompanySignatureId() != null && b.getCompanySignatureId() != null
                && a.getCompanySignatureId().compareTo(b.getCompanySignatureId()) <= 0 ? a : b;
        CompanySignatureContractSignDTO other = base == a ? b : a;
        boolean signed = base.isSigned() || other.isSigned();
        int rowCount = base.getSignedSignatureRowCount() + other.getSignedSignatureRowCount();
        LocalDateTime d1 = base.getDocSignDate();
        LocalDateTime d2 = other.getDocSignDate();
        LocalDateTime docDate = latestNonNull(d1, d2);
        return base.toBuilder()
                .signed(signed)
                .docSignDate(docDate)
                .signedSignatureRowCount(rowCount)
                .build();
    }

    private static LocalDateTime latestNonNull(LocalDateTime a, LocalDateTime b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.isAfter(b) ? a : b;
    }


    @Transactional(readOnly = true)
    public List<ContractSignConditionGroupDTO> listContractSignStatusGroupedByCondition(
            BigDecimal financingRequestsId,
            BigDecimal buyerCompanyId) {

        BigDecimal match = financingRequestsRepository.resolveFinancingRequestBuyerCompanyMatch(
                financingRequestsId, buyerCompanyId);
        if (match == null || match.compareTo(BigDecimal.ONE) != 0) {
            throw new BaseException("دسترسی به وضعیت امضای این درخواست برای شرکت جاری مجاز نیست", ErrorCode.SIGNATURE_STATUS_ACCESS_DENIED.getCode(),
                    fmt("listContractSignStatusGroupedByCondition financingRequestsId=%s buyerCompanyId=%s match=%s",
                            financingRequestsId, buyerCompanyId, match));
        }

        RequestDocBundle docs = loadRequestDocsOrThrow(financingRequestsId);
        List<BigDecimal> orderedConditions = resolveExpandedConditionIds(docs, buyerCompanyId);
        SignerDocSignIndex docSignIndex = SignerDocSignIndex.scan(docs.allDocs(), financingRequestsDocSignRepository);

        List<ContractSignConditionGroupDTO> groups = buildGroupsForCompany(
                docs, buyerCompanyId, orderedConditions, docSignIndex);
        applyNationalCodeSignPropagation(groups);
        return groups;
    }


    @Transactional(readOnly = true)
    public List<ContractSignConditionGroupDTO> listContractDiscountSignStatusGroupedByCondition(
            BigDecimal financingRequestsId,
            BigDecimal buyerCompanyId) {


        BigDecimal match = financingRequestsRepository.resolveFinancingRequestBeneficiaryDiscountCompanyMatch(
                financingRequestsId, buyerCompanyId);
        if (match == null || match.compareTo(BigDecimal.ONE) != 0) {
            throw new BaseException("دسترسی به وضعیت امضای این درخواست برای شرکت جاری مجاز نیست", ErrorCode.VALIDATION_FAILED.getCode(),
                    fmt("listContractDiscountSignStatusGroupedByCondition financingRequestsId=%s buyerCompanyId=%s match=%s",
                            financingRequestsId, buyerCompanyId, match));
        }

        RequestDocBundle docs = loadRequestDocsOrThrow(financingRequestsId);
        List<BigDecimal> orderedConditions = resolveExpandedConditionIds(docs, buyerCompanyId);
        SignerDocSignIndex docSignIndex = SignerDocSignIndex.scan(docs.allDocs(), financingRequestsDocSignRepository);

        List<ContractSignConditionGroupDTO> groups = buildGroupsForCompany(
                docs, buyerCompanyId, orderedConditions, docSignIndex);
        applyNationalCodeSignPropagation(groups);
        return groups;
    }


    private RequestDocBundle loadRequestDocsOrThrow(BigDecimal financingRequestsId) {
        List<FinancingRequestsDoc> enabledDocs = financingRequestsDocRepository.findByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(
                financingRequestsId, DOC_ENABLED);
        List<FinancingRequestsDoc> allDocs = financingRequestsDocRepository.findByFinancingRequestsIdOrderByCreateDateDesc(
                financingRequestsId);
        if (enabledDocs.isEmpty() && allDocs.isEmpty()) {
            throw new BaseException("قرارداد برای درخواست مالی یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("loadRequestDocsOrThrow financingRequestsId=%s enabledDocs=0 allDocs=0", financingRequestsId));
        }
        return new RequestDocBundle(enabledDocs, allDocs);
    }


    private List<BigDecimal> resolveExpandedConditionIds(RequestDocBundle docs, BigDecimal buyerCompanyId) {
        Set<BigDecimal> seedConditions = new LinkedHashSet<>();
        addNonNullConditionIdsFromDocs(docs.enabledDocs(), seedConditions);
        if (seedConditions.isEmpty()) {
            addNonNullConditionIdsFromDocs(docs.allDocs(), seedConditions);
        }
        if (seedConditions.isEmpty()) {
            addConditionIdsFromDocSignRowsForCompany(docs, buyerCompanyId, seedConditions);
        }
        if (seedConditions.isEmpty()) {
            addConditionIdsFromActiveCompanySignatures(buyerCompanyId, seedConditions);
        }

        Set<BigDecimal> groupConditions = new LinkedHashSet<>(seedConditions);
        if (!seedConditions.isEmpty()) {
            List<BigDecimal> cifs = companySignatureRepository.findDistinctCifByCompanyIdAndConditionIdIn(
                    buyerCompanyId, new ArrayList<>(seedConditions));
            if (!cifs.isEmpty()) {
                groupConditions.addAll(companySignatureRepository.findDistinctConditionIdByCompanyIdAndCifIn(
                        buyerCompanyId, cifs));
            }
        }

        if (groupConditions.isEmpty()) {
            throw new BaseException("شرایط امضا برای قراردادهای این درخواست ثبت نشده است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resolveExpandedConditionIds buyerCompanyId=%s seedSize=%s",
                            buyerCompanyId, seedConditions.size()));
        }

        return groupConditions.stream()
                .sorted(Comparator.nullsLast(BigDecimal::compareTo))
                .collect(Collectors.toList());
    }

    private static void addNonNullConditionIdsFromDocs(List<FinancingRequestsDoc> docs, Set<BigDecimal> out) {
        docs.stream()
                .map(FinancingRequestsDoc::getCompanySignatureConditionId)
                .filter(Objects::nonNull)
                .forEach(out::add);
    }


    private void addConditionIdsFromDocSignRowsForCompany(
            RequestDocBundle docs,
            BigDecimal buyerCompanyId,
            Set<BigDecimal> out) {
        Set<BigDecimal> signatureIds = new LinkedHashSet<>();
        for (FinancingRequestsDoc d : docs.allDocs()) {
            if (d.getFinancingRequestsDocId() == null) {
                continue;
            }
            for (FinancingRequestsDocSign row : financingRequestsDocSignRepository.findByFinancingRequestsSignId(
                    d.getFinancingRequestsDocId())) {
                if (row.getSignatureId() != null) {
                    signatureIds.add(row.getSignatureId());
                }
            }
        }
        if (signatureIds.isEmpty()) {
            return;
        }
        for (CompanySignature cs : companySignatureRepository.findAllById(signatureIds)) {
            if (cs.getCompanyId() != null
                    && cs.getCompanyId().compareTo(buyerCompanyId) == 0
                    && cs.getConditionId() != null) {
                out.add(cs.getConditionId());
            }
        }
    }


    private void addConditionIdsFromActiveCompanySignatures(BigDecimal buyerCompanyId, Set<BigDecimal> out) {
        for (CompanySignature cs : companySignatureRepository.findAllByCompanyId(buyerCompanyId)) {
            if (cs.getStatus() != null && cs.getStatus().compareTo(BigDecimal.ONE) == 0 && cs.getConditionId() != null) {
                out.add(cs.getConditionId());
            }
        }
    }


    private List<ContractSignConditionGroupDTO> buildGroupsForCompany(
            RequestDocBundle docs,
            BigDecimal buyerCompanyId,
            List<BigDecimal> orderedConditions,
            SignerDocSignIndex docSignIndex) {

        Optional<FinancingRequestsDoc> fallbackContractDoc = pickLatestDocByCreateDate(docs.enabledDocs())
                .or(() -> pickLatestDocByCreateDate(docs.allDocs()));

        List<ContractSignConditionGroupDTO> groups = new ArrayList<>();
        for (BigDecimal conditionId : orderedConditions) {
            Optional<FinancingRequestsDoc> docOpt = pickLatestDocForCondition(docs.enabledDocs(), conditionId);
            if (docOpt.isEmpty()) {
                docOpt = pickLatestDocForCondition(docs.allDocs(), conditionId);
            }
            if (docOpt.isEmpty()) {
                docOpt = fallbackContractDoc;
            }
            BigDecimal docId = docOpt.map(FinancingRequestsDoc::getFinancingRequestsDocId).orElse(null);

            List<CompanySignature> signatures = companySignatureRepository.findByCompanyIdAndConditionId(
                    buyerCompanyId, conditionId);

            List<CompanySignatureContractSignDTO> signers = signatures.stream()
                    .sorted(Comparator.comparing(CompanySignature::getNationalCode, Comparator.nullsLast(String::compareTo))
                            .thenComparing(CompanySignature::getCompanySignatureId, Comparator.nullsLast(BigDecimal::compareTo)))
                    .map(cs -> toSignerDto(cs, docSignIndex))
                    .collect(Collectors.toList());

            groups.add(ContractSignConditionGroupDTO.builder()
                    .conditionId(conditionId)
                    .financingRequestsDocId(docId)
                    .signers(signers)
                    .build());
        }
        return groups;
    }

    private record RequestDocBundle(List<FinancingRequestsDoc> enabledDocs, List<FinancingRequestsDoc> allDocs) {
    }


    private static final class SignerDocSignIndex {
        private final Map<BigDecimal, FinancingRequestsDocSign> latestEligibleRowBySignatureId = new HashMap<>();
        private final Map<BigDecimal, Integer> eligibleRowCountBySignatureId = new HashMap<>();
        private final Set<String> signerNationalCodesOnEligibleRows = new HashSet<>();

        static SignerDocSignIndex scan(List<FinancingRequestsDoc> allDocs, FinancingRequestsDocSignRepository repo) {
            SignerDocSignIndex idx = new SignerDocSignIndex();
            for (FinancingRequestsDoc d : allDocs) {
                if (d.getFinancingRequestsDocId() == null) {
                    continue;
                }
                for (FinancingRequestsDocSign row : repo.findByFinancingRequestsSignId(d.getFinancingRequestsDocId())) {
                    if (!isEligibleDocSignRow(row)) {
                        continue;
                    }
                    if (row.getSignatureId() != null) {
                        idx.eligibleRowCountBySignatureId.merge(row.getSignatureId(), 1, Integer::sum);
                        idx.latestEligibleRowBySignatureId.merge(row.getSignatureId(), row, FinancingRequestSignatureStatusService::newerDocSignRow);
                    }
                    if (row.getSignerNationalCode() != null && !row.getSignerNationalCode().isBlank()) {
                        idx.signerNationalCodesOnEligibleRows.add(row.getSignerNationalCode().trim());
                    }
                }
            }
            return idx;
        }

        FinancingRequestsDocSign latestRowForSignature(BigDecimal companySignatureId) {
            return companySignatureId == null ? null : latestEligibleRowBySignatureId.get(companySignatureId);
        }

        int eligibleRowCountForSignature(BigDecimal companySignatureId) {
            return companySignatureId == null
                    ? 0
                    : eligibleRowCountBySignatureId.getOrDefault(companySignatureId, 0);
        }

        boolean nationalCodeHasEligibleSignerRow(String nationalCode) {
            return nationalCode != null
                    && !nationalCode.isBlank()
                    && signerNationalCodesOnEligibleRows.contains(nationalCode.trim());
        }
    }

    private static FinancingRequestsDocSign newerDocSignRow(FinancingRequestsDocSign a, FinancingRequestsDocSign b) {
        LocalDateTime ta = a.getSignDate();
        LocalDateTime tb = b.getSignDate();
        if (ta != null && tb != null) {
            return ta.isAfter(tb) ? a : b;
        }
        if (ta != null) {
            return a;
        }
        return b;
    }

    private static boolean isEligibleDocSignRow(FinancingRequestsDocSign row) {
        if (row.getSignFile() == null || row.getSignFile().isBlank()) {
            return false;
        }
        if (row.getIsEnable() != null && row.getIsEnable().compareTo(BigDecimal.ONE) != 0) {
            return false;
        }
        return true;
    }

    private static void applyNationalCodeSignPropagation(List<ContractSignConditionGroupDTO> groups) {
        if (groups == null) {
            return;
        }
        Map<String, LocalDateTime> latestSignDateByNationalCode = new HashMap<>();
        for (ContractSignConditionGroupDTO g : groups) {
            if (g == null || g.getSigners() == null) {
                continue;
            }
            for (CompanySignatureContractSignDTO s : g.getSigners()) {
                if (s == null || !s.isSigned() || s.getNationalCode() == null || s.getNationalCode().isBlank()) {
                    continue;
                }
                String nc = s.getNationalCode().trim();
                LocalDateTime d = s.getDocSignDate();
                // HashMap.merge(nc, null, ...) throws NPE — signed via national code can leave docSignDate null
                latestSignDateByNationalCode.compute(nc, (k, existing) -> {
                    if (d == null) {
                        return existing;
                    }
                    if (existing == null) {
                        return d;
                    }
                    return existing.isAfter(d) ? existing : d;
                });
            }
        }
        for (ContractSignConditionGroupDTO g : groups) {
            if (g == null || g.getSigners() == null) {
                continue;
            }
            for (CompanySignatureContractSignDTO s : g.getSigners()) {
                if (s == null || s.getNationalCode() == null || s.getNationalCode().isBlank()) {
                    continue;
                }
                String nc = s.getNationalCode().trim();
                LocalDateTime latest = latestSignDateByNationalCode.get(nc);
                if (latest == null) {
                    continue;
                }
                if (!s.isSigned()) {
                    s.setSigned(true);
                    s.setDocSignDate(latest);
                } else if (s.getDocSignDate() == null || s.getDocSignDate().isBefore(latest)) {
                    s.setDocSignDate(latest);
                }
            }
        }
    }

    private static Optional<FinancingRequestsDoc> pickLatestDocByCreateDate(List<FinancingRequestsDoc> docs) {
        return docs.stream()
                .max(Comparator.comparing(FinancingRequestsDoc::getCreateDate, Comparator.nullsLast(Comparator.naturalOrder())));
    }

    private static Optional<FinancingRequestsDoc> pickLatestDocForCondition(
            List<FinancingRequestsDoc> docs,
            BigDecimal conditionId) {
        return docs.stream()
                .filter(d -> conditionId != null && conditionId.equals(d.getCompanySignatureConditionId()))
                .max(Comparator.comparing(FinancingRequestsDoc::getCreateDate, Comparator.nullsLast(Comparator.naturalOrder())));
    }

    private static CompanySignatureContractSignDTO toSignerDto(CompanySignature cs, SignerDocSignIndex index) {
        FinancingRequestsDocSign docSign = index.latestRowForSignature(cs.getCompanySignatureId());
        int rowCount = index.eligibleRowCountForSignature(cs.getCompanySignatureId());
        boolean signedBySignatureId = rowCount > 0;
        boolean signedByNationalCodeInTable = cs.getNationalCode() != null
                && index.nationalCodeHasEligibleSignerRow(cs.getNationalCode());
        boolean signed = signedBySignatureId || signedByNationalCodeInTable;
        return CompanySignatureContractSignDTO.builder()
                .companySignatureId(cs.getCompanySignatureId())
                .companyId(cs.getCompanyId())
                .conditionId(cs.getConditionId())
                .cif(cs.getCif())
                .nationalCode(cs.getNationalCode())
                .clientName(cs.getClientName())
                .status(cs.getStatus())
                .place(cs.getPlace())
                .signNeedNo(cs.getSignNeedNo())
                .stamp(cs.getStamp())
                .mobile(cs.getMobile())
                .postalcode(cs.getPostalcode())
                .nationalCodeSerial(cs.getNationalCodeSerial())
                .birthDate(cs.getBirthDate())
                .name(cs.getName())
                .family(cs.getFamily())
                .iscomplete(cs.getIscomplete())
                .isStartSign(cs.getIsStartSign())
                .createDate(cs.getCreateDate())
                .modifyDate(cs.getModifyDate())
                .signed(signed)
                .docSignDate(docSign != null ? docSign.getSignDate() : null)
                .signedSignatureRowCount(rowCount)
                .build();
    }
}
