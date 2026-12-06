package caspco.ir.scf.dto;

import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.CompanyAccounts;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.User;
import caspco.ir.scf.util.OracleDateConverter;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BankTransferCodeRequest {


    @JsonProperty("senderBranchSwiftCode")
    private String senderBranchSwiftCode;

    @JsonProperty("callReferenceId")
    private String callReferenceId;

    @JsonProperty("baratCode")
    private String baratCode;

    @JsonProperty("transferType")
    private String transferType;

    @JsonProperty("transferId")
    private Long transferId;


    @JsonProperty("amount")
    private Long amount;


    @JsonProperty("newOwner")
    private CustomerInfo newOwner;

    @JsonProperty("currentOwner")
    private CurrentOwner currentOwner;


    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CurrentOwner {
        @JsonProperty("shahabId")
        private String shahabId;
        @JsonProperty("nationalIdNumber")
        private String nationalIdNumber;

        @JsonProperty("customerType")
        private String customerType; // LEGAL or REAL

    }


    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerInfo {
        @JsonProperty("shahabId")
        private String shahabId;

        @JsonProperty("nationalIdNumber")
        private String nationalIdNumber;

        @JsonProperty("customerType")
        private String customerType; // LEGAL or REAL

        @JsonProperty("nameAndFamily")
        private String nameAndFamily;

        @JsonProperty("idNumber")
        private String idNumber;

        @JsonProperty("birthDate")
        private String birthDate;

        @JsonProperty("registrationDate")
        private String registrationDate;

        @JsonProperty("birthCityCode")
        private Integer birthCityCode;

        @JsonProperty("registrationCityCode")
        private Integer registrationCityCode;

        @JsonProperty("phoneNumber")
        private String phoneNumber;

        @JsonProperty("postalCode")
        private String postalCode;

        @JsonProperty("customerGenderType")
        private String customerGenderType; // COMPANY, MALE, FEMALE

        @JsonProperty("shebaNumber")
        private String shebaNumber; // Optional, typically for beneficiary
    }


    public static BankTransferCodeRequest fromFinancingRequest(
            FinancingRequests fr,
            Company sellerCompany,
            Company buyerCompany,
            Optional<User> sellerUser,
            Optional<User> buyerUser,
            String senderBranchSwiftCode,
            OracleDateConverter oracleDateConverter,
            FinancingRequests rootFr,
            FinancingRequests parentFr

    ) {

        Long amount = fr.getApprovedAmount().longValue();

        Long transId;
        if (fr.getTransferType().equals("DRAFT_PARTIAL_TRANSFER") || fr.getTransferType().equals("DRAFT_PARTIAL_DISCOUNTING")) {
            transId = parentFr.getCreditType().compareTo(BigDecimal.ONE) == 0 ? null : Long.parseLong(parentFr.getSepamBaratNumber());
        } else {
            transId = null;
        }


        return BankTransferCodeRequest.builder()
                .senderBranchSwiftCode(senderBranchSwiftCode)
                .callReferenceId("")
                .transferType(fr.getTransferType())
                .baratCode(rootFr.getSepamBaratNumber())
                .transferId(transId)
                .amount(amount)
                .currentOwner(companyToCurrentOwnerInfo(sellerCompany, sellerUser))
                .newOwner(companyToCustomerInfo(buyerCompany, buyerUser))
                .build();
    }

    private static CurrentOwner companyToCurrentOwnerInfo(Company company, Optional<User> userOpt) {
        String customerGenderType = null;
        if (company.getCompanyType() == CompanyType.REAL) {
            customerGenderType = "REAL";
        } else {
            customerGenderType = "LEGAL";
        }

        return CurrentOwner.builder()
                .shahabId(getShahabCodeFromCompanyAccounts(company))
                .nationalIdNumber(company.getNationalId())
                .customerType(customerGenderType)
                .build();


    }

    private static CustomerInfo companyToCustomerInfo(Company company, Optional<User> userOpt) {
        if (company == null) {
            return null;
        }
        String shahabId = getShahabCodeFromCompanyAccounts(company);

        String iban = getIbanFromCompanyAccounts(company);

        String customerType = company.getCompanyType() != null ? company.getCompanyType().name() : null;

        String customerGenderType = null;
        String phoneNumber = null;
        String idNumber = null;
        String registerDate = null;
        String birthDate = null;

        if (userOpt.isPresent() && company.getCompanyType() == CompanyType.REAL) {
            User u = userOpt.get();

            customerGenderType = u.getGender().intValue() == 1 ? "MALE" : "FEMALE";

            idNumber = u.getShenasnameNo();
            phoneNumber = "0098" + u.getMobile().substring(1);
            registerDate = u.getBirthDate();
            birthDate = u.getBirthDate();


        } else {
            phoneNumber = "0098" + company.getPhone().substring(1);
            customerGenderType = "COMPANY";
            idNumber = company.getRegisterId();
            registerDate = company.getRegistrationDate();
            birthDate = company.getRegistrationDate();

        }


        return CustomerInfo.builder()
                .shahabId(shahabId)
                .nationalIdNumber(company.getNationalId())
                .customerType(customerType)
                .nameAndFamily(company.getName())
                .idNumber(idNumber)
                .birthDate(birthDate)
                .registrationDate(registerDate)
                .birthCityCode(company.getBirthCityCode() != null ?
                        company.getBirthCityCode().intValue() : null)
                .registrationCityCode(company.getRegistrationCityCode() != null ?
                        company.getRegistrationCityCode().intValue() : null)
                .phoneNumber(phoneNumber)
                .postalCode(company.getPostalCode())
                .customerGenderType(customerGenderType)
                .shebaNumber(iban)
                .build();
    }


    private static String getShahabCodeFromCompanyAccounts(Company company) {
        if (company == null || company.getCompanyAccounts() == null || company.getCompanyAccounts().isEmpty()) {
            return null;
        }
        // Prefer primary account
        for (CompanyAccounts ca : company.getCompanyAccounts()) {
            if (BigDecimal.ONE.equals(ca.getIsPrimary()) && ca.getShahabCode() != null) {
                return ca.getShahabCode();
            }
        }
        // Fallback: first with shahabCode
        for (CompanyAccounts ca : company.getCompanyAccounts()) {
            if (ca.getShahabCode() != null) {
                return ca.getShahabCode();
            }
        }
        return null;
    }

    private static String getIbanFromCompanyAccounts(Company company) {
        if (company == null || company.getCompanyAccounts() == null || company.getCompanyAccounts().isEmpty()) {
            return null;
        }
        // Prefer primary account
        for (CompanyAccounts ca : company.getCompanyAccounts()) {
            if (BigDecimal.ONE.equals(ca.getIsPrimary()) && ca.getShahabCode() != null) {
                return ca.getIban();
            }
        }
        // Fallback: first with shahabCode
        for (CompanyAccounts ca : company.getCompanyAccounts()) {
            if (ca.getShahabCode() != null) {
                return ca.getIban();
            }
        }
        return null;
    }


}

