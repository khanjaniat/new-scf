package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SettlementInquiryByTaxIdResponse {

    @JsonProperty("result")
    private Result result;

    @JsonProperty("status")
    private Status status;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Result {

        @JsonProperty("data")
        private ResultData data;

        @JsonProperty("status")
        private Status status;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ResultData {

        @JsonProperty("executionStatus")
        private Boolean executionStatus;

        @JsonProperty("response")
        private TaxInvoiceResponse response;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TaxInvoiceResponse {

        @JsonProperty("id")
        private Long id;

        @JsonProperty("taxId")
        private String taxId;

        @JsonProperty("uniqueId")
        private String uniqueId;

        @JsonProperty("type")
        private Integer type;

        @JsonProperty("subject")
        private Integer subject;

        @JsonProperty("pattern")
        private Integer pattern;

        @JsonProperty("status")
        private Integer status;

        @JsonProperty("previousStatus")
        private Integer previousStatus;

        @JsonProperty("sellerBranchCode")
        private String sellerBranchCode;

        @JsonProperty("sellerCountingStatus")
        private Integer sellerCountingStatus;

        @JsonProperty("sellerEconomicNumber")
        private String sellerEconomicNumber;

        @JsonProperty("sellerIdentity")
        private String sellerIdentity;

        @JsonProperty("sellerName")
        private String sellerName;

        @JsonProperty("sellerNeedAction")
        private Integer sellerNeedAction;

        @JsonProperty("sellerTaxProfileId")
        private String sellerTaxProfileId;

        @JsonProperty("sellerRole")
        private Integer sellerRole;

        @JsonProperty("sellerPeriod")
        private Integer sellerPeriod;

        @JsonProperty("buyerEconomicNumber")
        private String buyerEconomicNumber;

        @JsonProperty("buyerIdentity")
        private String buyerIdentity;

        @JsonProperty("buyerName")
        private String buyerName;

        @JsonProperty("buyerNeedAction")
        private Integer buyerNeedAction;

        @JsonProperty("buyerTaxProfileId")
        private String buyerTaxProfileId;

        @JsonProperty("buyerRole")
        private Integer buyerRole;

        @JsonProperty("buyerPeriod")
        private Integer buyerPeriod;

        @JsonProperty("buyerBranchCode")
        private String buyerBranchCode;

        @JsonProperty("approvalAbility")
        private Integer approvalAbility;

        @JsonProperty("article6Status")
        private Integer article6Status;

        @JsonProperty("createDate")
        private String createDate;

        @JsonProperty("issuanceDate")
        private String issuanceDate;

        @JsonProperty("totalAmount")
        private BigDecimal totalAmount;

        @JsonProperty("totalOtherDutyAmount")
        private Long totalOtherDutyAmount;

        @JsonProperty("totalVatAmount")
        private Long totalVatAmount;

        @JsonProperty("updateDate")
        private String updateDate;

        @JsonProperty("reactionDate")
        private String reactionDate;

        @JsonProperty("endPreviousPeriodCountingStatus")
        private Integer endPreviousPeriodCountingStatus;

        @JsonProperty("startPreviousPeriodCountingStatus")
        private Integer startPreviousPeriodCountingStatus;

        @JsonProperty("sellerCallStatus")
        private Integer sellerCallStatus;

        @JsonProperty("buyerCallStatus")
        private Integer buyerCallStatus;

        @JsonProperty("metadata")
        private Metadata metadata;

        @JsonProperty("details")
        private InvoiceDetails details;

        @JsonProperty("items")
        private List<InvoiceItem> items;

        @JsonProperty("payments")
        private List<InvoicePayment> payments;

        @JsonProperty("fiscalId")
        private String fiscalId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Metadata {

        @JsonProperty("clientId")
        private String clientId;

        @JsonProperty("clientType")
        private String clientType;

        @JsonProperty("packetVersion")
        private String packetVersion;

        @JsonProperty("referenceNumber")
        private String referenceNumber;

        @JsonProperty("receivedDate")
        private Long receivedDate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class InvoiceDetails {

        @JsonProperty("sellerAddress")
        private String sellerAddress;

        @JsonProperty("sellerType")
        private String sellerType;

        @JsonProperty("sellerPostalCode")
        private String sellerPostalCode;

        @JsonProperty("sellerBranchName")
        private String sellerBranchName;

        @JsonProperty("sellerProfileStatus")
        private String sellerProfileStatus;

        @JsonProperty("sellerVatDebt")
        private Long sellerVatDebt;

        @JsonProperty("buyerIdentityRaw")
        private String buyerIdentityRaw;

        @JsonProperty("buyerType")
        private String buyerType;

        @JsonProperty("buyerTypeRaw")
        private String buyerTypeRaw;

        @JsonProperty("buyerAddress")
        private String buyerAddress;

        @JsonProperty("buyerPostalCode")
        private String buyerPostalCode;

        @JsonProperty("buyerBranchName")
        private String buyerBranchName;

        @JsonProperty("buyerProfileStatus")
        private String buyerProfileStatus;

        @JsonProperty("buyerCredit")
        private Long buyerCredit;

        @JsonProperty("buyerDeductibleCredit")
        private Long buyerDeductibleCredit;

        @JsonProperty("buyerNonDeductibleCredit")
        private Long buyerNonDeductibleCredit;

        @JsonProperty("article17TaxAmount")
        private Long article17TaxAmount;

        @JsonProperty("totalBeforeDiscountAmount")
        private Long totalBeforeDiscountAmount;

        @JsonProperty("totalAfterDiscountAmount")
        private Long totalAfterDiscountAmount;

        @JsonProperty("settlementMethod")
        private String settlementMethod;

        @JsonProperty("paidAmount")
        private Long paidAmount;

        @JsonProperty("settlementAmount")
        private Long settlementAmount;

        @JsonProperty("totalDiscountAmountRaw")
        private Long totalDiscountAmountRaw;

        @JsonProperty("totalDiscountAmount")
        private Long totalDiscountAmount;

        @JsonProperty("totalPaidVatAmount")
        private Long totalPaidVatAmount;

        @JsonProperty("totalTaxExcludedAmount")
        private Long totalTaxExcludedAmount;

        @JsonProperty("totalPaidOtherDutyAmount")
        private Long totalPaidOtherDutyAmount;

        @JsonProperty("unpaidOtherDutyAmount")
        private Long unpaidOtherDutyAmount;

        @JsonProperty("unpaidVatAmount")
        private Long unpaidVatAmount;

        @JsonProperty("serial")
        private String serial;

        @JsonProperty("lotteryPossibilityStatus")
        private String lotteryPossibilityStatus;

        @JsonProperty("buyerEconomicNumberRaw")
        private String buyerEconomicNumberRaw;

        @JsonProperty("reactorUserId")
        private String reactorUserId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class InvoiceItem {

        @JsonProperty("id")
        private Long id;

        @JsonProperty("invoiceId")
        private Long invoiceId;

        @JsonProperty("buyerCredit")
        private Long buyerCredit;

        @JsonProperty("buyerDeductibleCredit")
        private Long buyerDeductibleCredit;

        @JsonProperty("buyerNonDeductibleCredit")
        private Long buyerNonDeductibleCredit;

        @JsonProperty("buyerRole")
        private Integer buyerRole;

        @JsonProperty("paidAmount")
        private Long paidAmount;

        @JsonProperty("nonDeductibleSharingPercent")
        private Integer nonDeductibleSharingPercent;

        @JsonProperty("otherDutyAmount")
        private Long otherDutyAmount;

        @JsonProperty("otherLegalAmount")
        private Long otherLegalAmount;

        @JsonProperty("sellerRole")
        private Integer sellerRole;

        @JsonProperty("sharingType")
        private Integer sharingType;

        @JsonProperty("totalAmount")
        private Long totalAmount;

        @JsonProperty("updateDate")
        private String updateDate;

        @JsonProperty("vatAmount")
        private Long vatAmount;

        @JsonProperty("vatDebt")
        private Long vatDebt;

        @JsonProperty("paidVatAmount")
        private Long paidVatAmount;

        @JsonProperty("taxExcludedAmount")
        private Long taxExcludedAmount;

        @JsonProperty("createPeriodBuyerNonDeductibleCredit")
        private Long createPeriodBuyerNonDeductibleCredit;

        @JsonProperty("createPeriodBuyerDeductibleCredit")
        private Long createPeriodBuyerDeductibleCredit;

        @JsonProperty("details")
        private InvoiceItemDetails details;

        @JsonProperty("productId")
        private String productId;

        @JsonProperty("vatRate")
        private Integer vatRate;

        @JsonProperty("invoiceIssuanceDate")
        private Long invoiceIssuanceDate;

        @JsonProperty("invoiceCreateDate")
        private Long invoiceCreateDate;

        @JsonProperty("period")
        private Integer period;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class InvoiceItemDetails {

        @JsonProperty("descriptionRaw")
        private String descriptionRaw;

        @JsonProperty("description")
        private String description;

        @JsonProperty("unit")
        private String unit;

        @JsonProperty("quantity")
        private Integer quantity;

        @JsonProperty("fee")
        private Long fee;

        @JsonProperty("beforeDiscountAmount")
        private Long beforeDiscountAmount;

        @JsonProperty("discountAmount")
        private Long discountAmount;

        @JsonProperty("afterDiscountAmount")
        private Long afterDiscountAmount;

        @JsonProperty("otherDutyRate")
        private Integer otherDutyRate;

        @JsonProperty("otherLegalRate")
        private Integer otherLegalRate;

        @JsonProperty("paidOtherDutyAmount")
        private Long paidOtherDutyAmount;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class InvoicePayment {

        @JsonProperty("id")
        private Long id;

        @JsonProperty("paidAmount")
        private Long paidAmount;

        @JsonProperty("status")
        private Integer status;

        @JsonProperty("article6Status")
        private Integer article6Status;

        @JsonProperty("buyerCredit")
        private Long buyerCredit;

        @JsonProperty("buyerDeductibleCredit")
        private Long buyerDeductibleCredit;

        @JsonProperty("buyerNonDeductibleCredit")
        private Long buyerNonDeductibleCredit;

        @JsonProperty("reactionDate")
        private String reactionDate;

        @JsonProperty("createDate")
        private String createDate;

        @JsonProperty("invoiceId")
        private Long invoiceId;

        @JsonProperty("otherDutyAmount")
        private Long otherDutyAmount;

        @JsonProperty("paymentDate")
        private String paymentDate;

        @JsonProperty("registrar")
        private Integer registrar;

        @JsonProperty("sellerDebt")
        private Long sellerDebt;

        @JsonProperty("updateDate")
        private String updateDate;

        @JsonProperty("paidVatAmount")
        private Long paidVatAmount;

        @JsonProperty("details")
        private InvoicePaymentDetails details;

        @JsonProperty("invoiceIssuanceDate")
        private Long invoiceIssuanceDate;

        @JsonProperty("invoiceCreateDate")
        private Long invoiceCreateDate;

        @JsonProperty("period")
        private Integer period;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class InvoicePaymentDetails {

        @JsonProperty("initialPayment")
        private Boolean initialPayment;

        @JsonProperty("creditStatus")
        private String creditStatus;

        @JsonProperty("totalAmount")
        private Long totalAmount;

        @JsonProperty("transactions")
        private Object transactions;

        @JsonProperty("abanTransaction")
        private Boolean abanTransaction;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Status {

        @JsonProperty("statusCode")
        private Integer statusCode;

        @JsonProperty("message")
        private String message;
    }
}
