package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.CompanySignature;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class GetAllWithdrawalConditionCustomersResponse {
    private List<ConditionCustomerHeaderDTO> conditionCustomerHeaderDtoList;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ConditionCustomerHeaderDTO {
        private Long conditionId;
        private List<CreditConditionCustomerDTO> creditConditionCustomerDtos;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CreditConditionCustomerDTO {
        private Long clientId;
        private String nationalCode;
        private String clientTitle;
        private Integer place;
        private Integer signNeedNo;
        private Boolean stamp;
        private Boolean isActive;


    }


//    public static GetAllWithdrawalConditionCustomersResponse fromEntities(List<CompanySignature> companySignatures) {
//        if (companySignatures == null || companySignatures.isEmpty()) {
//            return GetAllWithdrawalConditionCustomersResponse.builder()
//                    .conditionCustomerHeaderDtoList(List.of())
//                    .build();
//        }
//
//        // Group by conditionId
//        Map<BigDecimal, List<CompanySignature>> groupedByCondition = companySignatures.stream()
//                .collect(Collectors.groupingBy(CompanySignature::getConditionId));
//
//        // Convert to DTOs
//        List<ConditionCustomerHeaderDTO> headerDtoList = groupedByCondition.entrySet().stream()
//                .map(entry -> {
//                    Long conditionId = entry.getKey() != null ? entry.getKey().longValue() : null;
//                    List<CreditConditionCustomerDTO> customerDtos = entry.getValue().stream()
//                            .map(CompanySignature::toCreditConditionCustomerDTO)
//                            .collect(Collectors.toList());
//
//                    return ConditionCustomerHeaderDTO.builder()
//                            .conditionId(conditionId)
//                            .creditConditionCustomerDtos(customerDtos)
//                            .build();
//                })
//                .collect(Collectors.toList());
//
//        return GetAllWithdrawalConditionCustomersResponse.builder()
//                .conditionCustomerHeaderDtoList(headerDtoList)
//                .build();
//    }


    public List<CompanySignature> toEntities(BigDecimal companyId, Company company) {
        List<CompanySignature> entities = new ArrayList<>();
        
        if (conditionCustomerHeaderDtoList == null || conditionCustomerHeaderDtoList.isEmpty()) {
            return entities;
        }

        for (ConditionCustomerHeaderDTO header : conditionCustomerHeaderDtoList) {
            if (header.getCreditConditionCustomerDtos() == null) {
                continue;
            }

            BigDecimal conditionId = header.getConditionId() != null 
                    ? BigDecimal.valueOf(header.getConditionId()) 
                    : null;

            for (CreditConditionCustomerDTO customer : header.getCreditConditionCustomerDtos()) {
                CompanySignature signature = CompanySignature.builder()
                        .companyId(companyId)
                        .company(company)
                        .conditionId(conditionId)
                        .cif(customer.getClientId() != null
                                ? BigDecimal.valueOf(customer.getClientId()) 
                                : null)
                        .nationalCode(customer.getNationalCode())
                        .clientName(customer.getClientTitle())
                        .place(customer.getPlace() != null 
                                ? BigDecimal.valueOf(customer.getPlace()) 
                                : null)
                        .signNeedNo(customer.getSignNeedNo() != null 
                                ? BigDecimal.valueOf(customer.getSignNeedNo()) 
                                : BigDecimal.ZERO)
                        .stamp(customer.getStamp() != null && customer.getStamp() 
                                ? BigDecimal.ONE 
                                : BigDecimal.ZERO)
                        .status(BigDecimal.ONE) // Default status
                        .build();

                entities.add(signature);
            }
        }

        return entities;
    }
}
