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
public class EndorsementFinalizeResponse {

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

        @JsonProperty("info")
        private ResultInfo info;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ResultInfo {
        @JsonProperty("multiSignedPdf")
        private String multiSignedPdf;

        @JsonProperty("isSuccessfullyInformed")
        private boolean isSuccessfullyInformed;

        @JsonProperty("endorsementSerialnumber")
        private String endorsementSerialnumber;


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


