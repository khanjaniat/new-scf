package caspco.ir.scf.dto;

import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.CompanyAccounts;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.User;

import java.math.BigDecimal;
import java.util.Optional;

import caspco.ir.scf.util.OracleDateConverter;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GetBaratCodeRequest {


    @JsonProperty("senderBranchSwiftCode")
    private String senderBranchSwiftCode;

    @JsonProperty("callReferenceId")
    private String callReferenceId;

    @JsonProperty("amount")
    private Long amount;

    @JsonProperty("baratDueDate")
    private String baratDueDate;

    @JsonProperty("issuer")
    private CustomerInfo issuer;

    @JsonProperty("beneficiary")
    private CustomerInfo beneficiary;


//    public static GetBaratCodeRequest fromFinancingRequest(
//            FinancingRequests fr,
//            Company sellerCompany,
//            Company buyerCompany,
//            String senderBranchSwiftCode) {
//
//        Long amount = fr.getApprovedAmount() != null
//                ? fr.getApprovedAmount().longValue()
//                : (fr.getRequestedAmount() != null ? fr.getRequestedAmount().longValue() : 0L);
//
//        Date dueDate = fr.getApprovedDueDate() != null
//                ? fr.getApprovedDueDate()
//                : fr.getRequestedDueDate();

    /// /        String bartuDate = null;
    /// /        if (dueDate != null) {
    /// /            bartuDate = new SimpleDateFormat("yyyyMMdd").format(dueDate);
    /// /        }
//        PersianDate persianDate = new PersianDate();
//        persianDate.gregorianToPersian(dueDate.getYear(), dueDate.getMonth(), dueDate.getDay());
//
//        return GetBaratCodeRequest.builder()
//                .senderBranchSwiftCode(senderBranchSwiftCode)
//                .callReferenceId(fr.getCallReferenceId())
//                .amount(amount)
//                .bartuDate(persianDate.toString())
//                .issuer(companyToCustomerInfo(buyerCompany, Optional.empty()))
//                .beneficiary(companyToCustomerInfo(sellerCompany, Optional.empty()))
//                .build();
//    }
    public static GetBaratCodeRequest fromFinancingRequest(
            FinancingRequests fr,
            Company sellerCompany,
            Company buyerCompany,
            Optional<User> sellerUser,
            Optional<User> buyerUser,
            String senderBranchSwiftCode,
            OracleDateConverter oracleDateConverter) {

        Long amount = fr.getApprovedAmount().longValue();

        Date dueDate = fr.getRequestedDueDate();
        String bartuDate = null;

        LocalDate localDate = dueDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        bartuDate = oracleDateConverter.georgianToShamsi(localDate).replace("/", "");


        return GetBaratCodeRequest.builder()
                .senderBranchSwiftCode(senderBranchSwiftCode)
                .callReferenceId("")
                .amount(amount)
                .baratDueDate(bartuDate)
                .issuer(companyToCustomerInfo(buyerCompany, buyerUser))
                .beneficiary(companyToCustomerInfo(sellerCompany, sellerUser))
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
            customerGenderType = "COMPANY";
            idNumber = company.getRegisterId();
           // phoneNumber = "0098" +  company.getPhone().substring(1);
            phoneNumber = "0098" + String.format("%010d", Long.parseLong(company.getPhone().substring(1)));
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
}

