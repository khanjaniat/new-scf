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
public class RequestInfoResponse {

    @JsonProperty("result")
    private EndorsementResponse.Result result;

    @JsonProperty("status")
    private EndorsementResponse.Status status;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Result {
        @JsonProperty("data")
        private EndorsementResponse.ResultData data;

        @JsonProperty("status")
        private EndorsementResponse.Status status;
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

        @JsonProperty("info")
        private EndorsementResponse.ResultInfo info;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ResultInfo {
        @JsonProperty("requestId")
        private String requestId;

        @JsonProperty("unSignedPdf")
        private String unSignedPdf;

        @JsonProperty("requestType")
        private String requestType;

        @JsonProperty("requesterNN")
        private String requesterNN;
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

