package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;


@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AddressStringByPostCodeResponse {

    @JsonProperty("result")
    private ResultWrapper result;

    @JsonProperty("status")
    private StatusInfo status;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ResultWrapper {
        @JsonProperty("data")
        private DataWrapper data;

        @JsonProperty("status")
        private StatusInfo status;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DataWrapper {
        @JsonProperty("ResCode")
        private int ResCode;

        @JsonProperty("ResMsg")
        private String ResMsg;

        @JsonProperty("Data")
        private List<PostCodeDataItem> Data;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PostCodeDataItem {
        @JsonProperty("ClientRowID")
        private int ClientRowID;

        @JsonProperty("Postcode")
        private String Postcode;

        @JsonProperty("Succ")
        private boolean Succ;

        @JsonProperty("Result")
        private ResultItem Result;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ResultItem {
        @JsonProperty("TraceID")
        private int TraceID;

        @JsonProperty("Value")
        private String Value;

        @JsonProperty("ErrorCode")
        private int ErrorCode;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StatusInfo {
        @JsonProperty("statusCode")
        private int statusCode;

        @JsonProperty("message")
        private String message;
    }


    public int getResCode() {
        return result != null && result.getData() != null ? result.getData().getResCode() : 0;
    }


    public List<PostCodeDataItem> getData() {
        return result != null && result.getData() != null && result.getData().getData() != null
                ? result.getData().getData()
                : Collections.emptyList();
    }


    public String getFirstAddressValue() {
        List<PostCodeDataItem> data = getData();
        return data.isEmpty() || data.get(0).getResult() == null ? null : data.get(0).getResult().getValue();
    }
}
