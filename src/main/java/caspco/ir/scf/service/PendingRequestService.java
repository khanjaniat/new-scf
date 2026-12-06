package caspco.ir.scf.service;

import caspco.ir.scf.dto.PendingFinancingRequestDTO;
import caspco.ir.scf.dto.PendingRequestsByTypeResponseDTO;
import caspco.ir.scf.model.CreditType;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.repository.FinancingRequestsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Slf4j
public class PendingRequestService {

    private final WorkflowService workflowService;
    private final FinancingRequestsRepository financingRequestsRepository;


    @Transactional(readOnly = true)
    public PendingRequestsByTypeResponseDTO getPendingRequestsByType(BigDecimal companyId, String userRole) {
        log.info("Getting pending requests by type for company: {}, role: {}", companyId, userRole);

        List<PendingFinancingRequestDTO> buyerRequests = workflowService.getPendingRequestsForBuyer(companyId, userRole);
        List<PendingFinancingRequestDTO> sellerRequests = workflowService.getPendingRequestsForSeller(companyId, userRole);

        List<PendingFinancingRequestDTO> allRequests = new ArrayList<>();
        buyerRequests.forEach(r -> allRequests.add(enrichWithRole(r, "BUYER")));
        sellerRequests.forEach(r -> allRequests.add(enrichWithRole(r, "SELLER")));

        return qualifyByRequestType(allRequests);
    }


//    @Transactional(readOnly = true)
//    public PendingRequestsByTypeResponseDTO getPendingRequestsByTypeForBuyer(BigDecimal companyId, String userRole) {
//        log.info("Getting pending requests by type for buyer, company: {}, role: {}", companyId, userRole);
//        List<PendingFinancingRequestDTO> buyerRequests = workflowService.getPendingRequestsForBuyer(companyId, userRole);
//        List<PendingFinancingRequestDTO> enriched = buyerRequests.stream()
//                .map(r -> enrichWithRole(r, "BUYER"))
//                .toList();
//        return qualifyByRequestType(enriched, "BUYER");
//    }


//    @Transactional(readOnly = true)
//    public PendingRequestsByTypeResponseDTO getPendingRequestsByTypeForSeller(BigDecimal companyId, String userRole) {
//        log.info("Getting pending requests by type for seller, company: {}, role: {}", companyId, userRole);
//        List<PendingFinancingRequestDTO> sellerRequests = workflowService.getPendingRequestsForSeller(companyId, userRole);
//        List<PendingFinancingRequestDTO> enriched = sellerRequests.stream()
//                .map(r -> enrichWithRole(r, "SELLER"))
//                .toList();
//        return qualifyByRequestType(enriched, "SELLER");
//    }

    private PendingFinancingRequestDTO enrichWithRole(PendingFinancingRequestDTO dto, String role) {
        return PendingFinancingRequestDTO.builder()
                .financingRequestsId(dto.getFinancingRequestsId())
                .creditAccountsId(dto.getCreditAccountsId())
                .buyerCompanyId(dto.getBuyerCompanyId())
                .buyerCompanyName(dto.getBuyerCompanyName())
                .sellerCompanyId(dto.getSellerCompanyId())
                .sellerCompanyName(dto.getSellerCompanyName())
                .requestedAmount(dto.getRequestedAmount())
                .requestedDueDate(dto.getRequestedDueDate())
                .approvedAmount(dto.getApprovedAmount())
                .approvedDueDate(dto.getApprovedDueDate())
                .status(dto.getStatus())
                .statusName(dto.getStatusName())
                .createdDate(dto.getCreatedDate())
                .callReferenceId(dto.getCallReferenceId())
                .subActionType(dto.getSubActionType())
                .sepamBaratNumber(dto.getSepamBaratNumber())
                .sepamTrackId(dto.getSepamTrackId())
                .currentStepId(dto.getCurrentStepId())
                .currentStepCode(dto.getCurrentStepCode())
                .currentStepName(dto.getCurrentStepName())
                .currentStepNameForUser(dto.getCurrentStepNameForUser())
                .workflowStatus(dto.getWorkflowStatus())
                .workflowModifyDate(dto.getWorkflowModifyDate())
                .allowedActions(dto.getAllowedActions())
                .actionComment(dto.getActionComment())
                .actionCommentRequired(dto.isActionCommentRequired())
                .pendingForRole(role)

                .build();
    }

    private PendingRequestsByTypeResponseDTO qualifyByRequestType(List<PendingFinancingRequestDTO> requests) {
        return qualifyByRequestType(requests, null);
    }


    private PendingRequestsByTypeResponseDTO qualifyByRequestType(List<PendingFinancingRequestDTO> requests,
                                                                   String pendingForRole) {
        if (requests.isEmpty()) {
            return PendingRequestsByTypeResponseDTO.builder().groups(Collections.emptyList()).build();
        }

        Set<BigDecimal> ids = requests.stream()
                .map(PendingFinancingRequestDTO::getFinancingRequestsId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<BigDecimal, RequestTypeInfo> typeMap = new HashMap<>();
        financingRequestsRepository.findAllById(ids).forEach(fr -> {
            RequestTypeInfo info = toRequestTypeInfo(fr);
            typeMap.put(fr.getFinancingRequestsId(), info);
        });

        Map<String, List<PendingFinancingRequestDTO>> grouped = new LinkedHashMap<>();
        for (PendingFinancingRequestDTO req : requests) {
            RequestTypeInfo info = typeMap.getOrDefault(req.getFinancingRequestsId(),
                    new RequestTypeInfo(null, null, null, null));
            String roleForKey = pendingForRole != null ? pendingForRole
                    : (req.getPendingForRole() != null ? req.getPendingForRole() : "UNKNOWN");
            String key = buildRequestTypeKey(info.creditTypeId, info.subActionType, roleForKey);
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(req);
        }

        String roleForGroup = pendingForRole;
        List<PendingRequestsByTypeResponseDTO.RequestTypeGroup> groups = grouped.entrySet().stream()
                .map(e -> {
                    PendingFinancingRequestDTO first = e.getValue().get(0);
                    RequestTypeInfo info = typeMap.get(first.getFinancingRequestsId());
                    if (info == null) {
                        info = new RequestTypeInfo(null, "", "", null);
                    }
                    String effectiveRole = roleForGroup != null ? roleForGroup
                            : (first.getPendingForRole() != null ? first.getPendingForRole() : "UNKNOWN");
                    return PendingRequestsByTypeResponseDTO.RequestTypeGroup.builder()
                            .requestTypeKey(e.getKey())
                            .creditTypeId(info.creditTypeId)
                            .creditTypeName(info.creditTypeName)
                            .creditTypeEname(info.creditTypeEname)
                            .subActionType(info.subActionType != null ? info.subActionType : first.getSubActionType())
                            .pendingForRole(effectiveRole)
                            .items(e.getValue())
                            .build();
                })
                .collect(Collectors.toList());

        return PendingRequestsByTypeResponseDTO.builder().groups(groups).build();
    }

    private String buildRequestTypeKey(BigDecimal creditTypeId, String subActionType, String pendingForRole) {
        String ct = creditTypeId != null ? creditTypeId.toString() : "0";
        String sa = subActionType != null && !subActionType.isEmpty() ? subActionType : "GENERAL";
        String pr = pendingForRole != null ? pendingForRole : "UNKNOWN";
        return ct + "_" + sa + "_" + pr;
    }

    private RequestTypeInfo toRequestTypeInfo(FinancingRequests fr) {
        BigDecimal creditTypeId = null;
        String creditTypeName = "";
        String creditTypeEname = "";
        if (fr.getCreditAccounts() != null && fr.getCreditAccounts().getCreditTypeEntity() != null) {
            CreditType ct = fr.getCreditAccounts().getCreditTypeEntity();
            creditTypeId = ct.getCreditTypeId();
            creditTypeName = ct.getName() != null ? ct.getName() : "";
            creditTypeEname = ct.getEname() != null ? ct.getEname() : "";
        }
        return new RequestTypeInfo(creditTypeId, creditTypeName, creditTypeEname, fr.getCreditTypeEntity().getName());
    }

    private record RequestTypeInfo(BigDecimal creditTypeId, String creditTypeName, String creditTypeEname,
                                   String subActionType) {
    }
}
