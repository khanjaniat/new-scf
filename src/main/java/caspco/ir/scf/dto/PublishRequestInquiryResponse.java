package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PublishRequestInquiryResponse {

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

        @JsonProperty("resCode")
        private String resCode;

        @JsonProperty("resMessage")
        private String resMessage;

        @JsonProperty("requestId")
        private String requestId;

        @JsonProperty("clientName")
        private String clientName;

        @JsonProperty("enClientName")
        private String enClientName;

        @JsonProperty("state")
        private String state;

        @JsonProperty("info")
        private ResultInfo info;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ResultInfo {
        @JsonProperty("requestId")
        private String requestId;

        @JsonProperty("state")
        private String state;

        @JsonProperty("paymentId")
        private String paymentId;


        @JsonProperty("tpn")
        private String tpn;

        @JsonProperty("serialNumber")
        private String serialNumber;

        @JsonProperty("dueDate")
        private String dueDate;

        @JsonProperty("amount")
        private String amount;


        @JsonProperty("transferable")
        private boolean transferable;


        @JsonProperty("issuerType")
        private String issuerType;


        @JsonProperty("issuerNN")
        private String issuerNN;

        @JsonProperty("issuerSanaCheck")
        private boolean issuerSanaCheck;


        @JsonProperty("issuerCellPhone")
        private String issuerCellPhone;


        @JsonProperty("issuerFullName")
        private String issuerFullName;

        @JsonProperty("issuerAccountNumber")
        private String issuerAccountNumber;


        @JsonProperty("issuerPostalCode")
        private String issuerPostalCode;

        @JsonProperty("issuerDescription")
        private String issuerDescription;

        @JsonProperty("recipientType")
        private String recipientType;


        @JsonProperty("recipientNN")
        private String recipientNN;

        @JsonProperty("recipientCellphone")
        private String recipientCellphone;

        @JsonProperty("recipientFullName")
        private String recipientFullName;

        @JsonProperty("recipientAddress")
        private String recipientAddress;

        @JsonProperty("recipientAccountNumber")
        private String recipientAccountNumber;


        @JsonProperty("recipientPostalCode")
        private String recipientPostalCode;

        @JsonProperty("recipientComment")
        private boolean recipientComment;

        @JsonProperty("recipientDescription")
        private String recipientDescription;

        @JsonProperty("recipientSanaCheck")
        private boolean recipientSanaCheck;

        @JsonProperty("acceptedAmount")
        private String acceptedAmount;

        @JsonProperty("sepamCode")
        private String sepamCode;

        @JsonProperty("paymentPlace")
        private String paymentPlace;


        @JsonProperty("ownerType")
        private String ownerType;


        @JsonProperty("ownerNN")
        private String ownerNN;


        @JsonProperty("ownerCellphone")
        private String ownerCellphone;



        @JsonProperty("ownerFullName")
        private String ownerFullName;

        @JsonProperty("pdf")
        private String pdf;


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

