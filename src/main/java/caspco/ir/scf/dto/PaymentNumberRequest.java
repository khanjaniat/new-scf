package caspco.ir.scf.dto;

import caspco.ir.scf.model.Company;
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
public class PaymentNumberRequest {

    @JsonProperty("issuerType")
    private String issuerType; // C for Company, etc.

    @JsonProperty("issuerNN")
    private String issuerNN; // Issuer National Number

    @JsonProperty("issuerSanaCheck")
    private Boolean issuerSanaCheck;

    @JsonProperty("recipientType")
    private String recipientType; // C for Company, etc.

    @JsonProperty("recipientNN")
    private String recipientNN; // Recipient National Number

    @JsonProperty("ownerType")
    private String ownerType; // C for Company, etc.

    @JsonProperty("ownerNN")
    private String ownerNN; // Owner National Number

    @JsonProperty("amount")
    public BigDecimal amount;

    @JsonProperty("sepamCode")
    private String sepamCode;


    public static PaymentNumberRequest fromFinancingRequest(
            FinancingRequests fr,
            Company sellerCompany,
            Company buyerCompany,
            Company providerCompany) {



        return PaymentNumberRequest.builder()
                .issuerType(buyerCompany.getCompanyType().getDbValue() == 1 ? "I" : "C"                        )
                .issuerNN(buyerCompany.getNationalId())
                .issuerSanaCheck(true)
                .recipientType( providerCompany.getCompanyType().getDbValue() == 1 ? "I" : "C")
                .recipientNN(providerCompany.getNationalId() )
                .ownerType(sellerCompany.getCompanyType().getDbValue() == 1 ? "I" : "C")
                .ownerNN(sellerCompany.getNationalId())
                .amount(fr.getApprovedAmount())
                .sepamCode(fr.getSepamBaratNumber())
                .build();
    }
}

