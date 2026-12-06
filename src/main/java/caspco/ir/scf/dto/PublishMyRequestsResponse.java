package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PublishMyRequestsResponse {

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
            private List<RequestInfo> info;

            @Data
            @Builder
            @NoArgsConstructor
            @AllArgsConstructor
            @JsonIgnoreProperties(ignoreUnknown = true)
            public static class RequestInfo {

                @JsonProperty("requestId")
                private String requestId;

                @JsonProperty("paymentId")
                private String paymentId;

                @JsonProperty("tpn")
                private String tpn;

                @JsonProperty("dueDate")
                private String dueDate;

                @JsonProperty("amount")
                private String amount;

                @JsonProperty("creationDate")
                private String creationDate;

                @JsonProperty("creationTime")
                private String creationTime;

                @JsonProperty("state")
                private String state;

                @JsonProperty("transferable")
                private String transferable;

                @JsonProperty("issuerType")
                private String issuerType;

                @JsonProperty("issuerNN")
                private String issuerNN;

                @JsonProperty("issuerSanaCheck")
                private String issuerSanaCheck;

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
                private String recipientComment;

                @JsonProperty("recipientDescription")
                private String recipientDescription;

                @JsonProperty("recipientSanaCheck")
                private String recipientSanaCheck;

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

                @JsonProperty("serialNumber")
                private String serialNumber;
            }
        }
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
