package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class GetCustomerInfoResponseDTO {

    private String cif;
    private String code;
    private String foreignName;
    private String gender;
    private String name;
    private String title;
    private String genderTitle;
    private String clientType;
    private String nationality;
    private String nationalityTitle;
    private String firstName;
    private String lastName;
    private String englishFirstName;
    private String identityNo;
    private String fatherName;
    private String registrationCode;
    private String economicCode;
    private String birthPlace;
    private String foundationPlace;
    private String birthPlaceTitle;
    private String foundationPlaceTitle;
    private String birthDate;
    private String foundationDate;
    private String issuePlace;
    private String issuePlaceTilte;
    private Integer employeeCount;
    private String corporateType;
    private String englishLastName;
    private String occupation;
    private String enable;
    private String postalCode;
    private String address;
    private String defaultMobile;
    private String defaultTelephone;
    private String clientGroup;
    private Boolean blackListFlag;
    private ChCustomerTransactionRoofBeanDTO chCustomerTransactionRoofBean;
    private String clientCurrentLevel;
    private String corporateIdStatusCode;
    private String shahabcode;


    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ChCustomerTransactionRoofBeanDTO {
        private Long dailyTransaction;
        private Long monthlyTransaction;
    }
}
