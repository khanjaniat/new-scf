package caspco.ir.scf.dto;

import caspco.ir.scf.model.*;
import caspco.ir.scf.util.OracleDateConverter;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublishSepamRequest {

    @JsonProperty("paymentId")
    private String paymentId;

    @JsonProperty("requestId")
    private String requestId;

    @JsonProperty("issuerSanaCheck")
    private Boolean issuerSanaCheck;

    @JsonProperty("issuerCellphone")
    private String issuerCellphone;

    @JsonProperty("issuerFullName")
    private String issuerFullName;

    @JsonProperty("issuerAccountNumber")
    private String issuerAccountNumber;

    @JsonProperty("issuerAddress")
    private String issuerAddress;

    @JsonProperty("issuerPostalCode")
    private String issuerPostalCode;

    @JsonProperty("issuerDescription")
    private String issuerDescription;

    @JsonProperty("recipientCellphone")
    private String recipientCellphone;

    @JsonProperty("recipientFullName")
    private String recipientFullName;

    @JsonProperty("recipientAddress")
    private String recipientAddress;

    @JsonProperty("recipientSanaCheck")
    private Boolean recipientSanaCheck;

    @JsonProperty("recipientAccountNumber")
    private String recipientAccountNumber;

    @JsonProperty("ownerCellphone")
    private String ownerCellphone;

    @JsonProperty("ownerFullName")
    private String ownerFullName;

    @JsonProperty("paymentPlace")
    private String paymentPlace;

    @JsonProperty("dueDate")
    private String dueDate;

    @JsonProperty("transferable")
    private Boolean transferable;


    public static PublishSepamRequest fromFinancingRequestToSepamRequest(
            FinancingRequests fr,
            Company sellerCompany,
            Company buyerCompany,
            Optional<User> sellerUser,
            Optional<User> buyerUser,
            String senderBranchSwiftCode,
            OracleDateConverter oracleDateConverter,
            FeePay feePay,
            CompanyAccounts buyerCompanyIdAndStatusAndIsPrimary,
            Company provider,
            CompanyAccounts providerCompanyIdAndStatusAndIsPrimary
    ) {

        Long amount = fr.getApprovedAmount() != null
                ? fr.getApprovedAmount().longValue()
                : (fr.getRequestedAmount() != null ? fr.getRequestedAmount().longValue() : 0L);

        Date dueDate = fr.getRequestedDueDate();


        LocalDate localDate = dueDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        String bartuDate = oracleDateConverter.georgianToShamsi(localDate).replace("/", "");


        String sellerPhoneNumber;

        if (sellerUser.isPresent() && sellerCompany.getCompanyType() == CompanyType.REAL) {
            User u = sellerUser.get();
            sellerPhoneNumber = u.getMobile().substring(1);
        } else {
            sellerPhoneNumber = sellerCompany.getPhone();
//            sellerPhoneNumber = String.format("%010d", Long.parseLong(sellerCompany.getPhone()));
        }

        String buyerPhoneNumber;

        if (buyerUser.isPresent() && buyerCompany.getCompanyType() == CompanyType.REAL) {
            User u = sellerUser.get();
            buyerPhoneNumber = u.getMobile().substring(1);
        } else {
            buyerPhoneNumber = sellerCompany.getPhone();
//            buyerPhoneNumber = String.format("%010d", Long.parseLong(buyerCompany.getPhone()));
        }


        return PublishSepamRequest.builder()

                .paymentId(String.valueOf(feePay.getRrn()))
                .requestId(feePay.getRequestId())
                .issuerSanaCheck(true)
                //buyer
                .issuerCellphone(buyerPhoneNumber)
                .issuerFullName(buyerCompany.getName())
                .issuerAccountNumber(buyerCompanyIdAndStatusAndIsPrimary.getIban())
                .issuerAddress(buyerCompany.getAddress().substring(0, Math.min(80, buyerCompany.getAddress().length())))
                .issuerPostalCode(buyerCompany.getPostalCode())


                //provider
                .recipientCellphone(provider.getPhone())
                .recipientFullName(provider.getName())
                .recipientAddress(provider.getAddress().substring(0, Math.min(80, provider.getAddress().length())))
                .recipientSanaCheck(true)
                .recipientAccountNumber(providerCompanyIdAndStatusAndIsPrimary.getIban())

                //selele
                .ownerCellphone(sellerPhoneNumber)
                .ownerFullName(sellerCompany.getName())
                .paymentPlace(sellerCompany.getAddress().substring(0, Math.min(80, sellerCompany.getAddress().length())))

                .dueDate(bartuDate)
                .transferable(true)


                .build();
    }
}

