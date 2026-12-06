package caspco.ir.scf.dto;

import caspco.ir.scf.model.*;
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
public class EndorsementRequest {

    @JsonProperty("draftId")
    private String draftId;

    @JsonProperty("ownerNN")
    private String ownerNN;


    @JsonProperty("ownerSanaCheck")
    private boolean ownerSanaCheck;

    @JsonProperty("ownerCellphone")
    private String ownerCellphone;

    @JsonProperty("ownerAccountNumber")
    private String ownerAccountNumber;

    @JsonProperty("ownerAddress")
    private String ownerAddress;


    @JsonProperty("recipientType")
    private String recipientType;

    @JsonProperty("recipientNN")
    private String recipientNN;

    @JsonProperty("recipientCellphone")
    private String recipientCellphone;

    @JsonProperty("recipientFullName")
    private String recipientFullName;

    @JsonProperty("paymentPlace")
    private String paymentPlace;

    @JsonProperty("amount")
    private Long amount;

    @JsonProperty("endorsementSerialnumber")
    private String endorsementSerialnumber;

    @JsonProperty("sepamTransferCode")
    private Long sepamTransferCode;


    @JsonProperty("sepamTransferType")
    private String sepamTransferType;

    @JsonProperty("description")
    private String description;


    public static EndorsementRequest fromFinancingRequest(
            FinancingRequests fr,
            Company sellerCompany,
            Company buyerCompany,
            Optional<User> sellerUser,
            Optional<User> buyerUser,
            String senderBranchSwiftCode,
            OracleDateConverter oracleDateConverter,
            FinancingRequests rootFr,
            CompanyAccounts buyerCompanyIdAndStatusAndIsPrimary,
            CompanyAccounts sellerCompanyIdAndStatusAndIsPrimary,
            FinancingRequestsDoc financingRequestsDoc,
            String endorsementSerialNumberByRootParentId
    ) {


        String sellerPhoneNumber;

        if (sellerUser.isPresent() && sellerCompany.getCompanyType() == CompanyType.REAL) {
            User u = sellerUser.get();
            sellerPhoneNumber = u.getMobile().substring(1);
        } else {
            sellerPhoneNumber = sellerCompany.getPhone();
        }

        String buyerPhoneNumber;


        if (buyerUser.isPresent() && buyerCompany.getCompanyType() == CompanyType.REAL) {
            User u = buyerUser.get();
            buyerPhoneNumber = u.getMobile().substring(1);

        } else {
            buyerPhoneNumber = buyerCompany.getPhone();

        }


        return EndorsementRequest.builder()
                .draftId(financingRequestsDoc.getDraftId())
                .ownerNN(sellerCompany.getNationalId())
                .ownerSanaCheck(true)
                .ownerCellphone(sellerPhoneNumber)
                .ownerAccountNumber(sellerCompanyIdAndStatusAndIsPrimary.getIban())
                .ownerAddress(sellerCompany.getAddress().substring(0, Math.min(80, sellerCompany.getAddress().length())))

                .recipientType(buyerCompany.getCompanyType().getDbValue() == 1 ? "I" : "C")
                .recipientNN(buyerCompany.getNationalId())
                .recipientCellphone(buyerPhoneNumber)
                .recipientFullName(buyerCompany.getName())
                .paymentPlace(buyerCompany.getAddress().substring(0, Math.min(80, buyerCompany.getAddress().length())))
                .amount(Long.valueOf(String.valueOf(fr.getApprovedAmount())))
                .endorsementSerialnumber(endorsementSerialNumberByRootParentId)
                .sepamTransferCode(Long.valueOf(fr.getSepamBaratNumber()))
                .sepamTransferType(fr.getTransferType())
                .description("")
                .build();

//                .ownerNN(sellerCompany.getNationalId())
//                .ownerSanaCheck(true)
//                .ownerCellphone(sellerPhoneNumber)
//                .ownerAccountNumber(sellerCompanyIdAndStatusAndIsPrimary.getIban())
//                .ownerAddress(sellerCompany.getAddress().substring(0, Math.min(200, sellerCompany.getAddress().length())))
//
//                .recipientType(buyerCompany.getCompanyType().getDbValue() == 1 ? "I" : "C")
//                .recipientNN(buyerCompany.getNationalId())
//                .recipientCellphone(buyerPhoneNumber)
//                .recipientFullName(buyerCompany.getName())
//                .recipientAccountNumber(buyerCompanyIdAndStatusAndIsPrimary.getIban())
//                .recipientShahabId(getShahabCodeFromCompanyAccounts(buyerCompany))
//                .recipientBirthDate(birthDate)
//                .recipientRegistrationDate(registerDate)
//                .recipientIdNumber(idNumber)
//                .recipientBirthCityCode(buyerCompany.getBirthCityCode().intValue())
//                .recipientRegistrationCityCode(buyerCompany.getRegistrationCityCode().intValue())
//                .recipientPostalCode(buyerCompany.getPostalCode())
//                .recipientGender(customerGenderType)
//                .amount(String.valueOf(fr.getApprovedAmount()))
//
//                .paymentPlace(buyerCompany.getAddress().substring(0, Math.min(200, buyerCompany.getAddress().length())))
//                .description("")
//                .draftId(financingRequestsDoc.getDraftId())
//                .build();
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
}

