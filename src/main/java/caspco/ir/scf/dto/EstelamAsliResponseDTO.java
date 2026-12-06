package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class EstelamAsliResponseDTO {
    private boolean hasError;
    private List<Object> errors;
    private ReturnValue returnValue;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ReturnValue {

        private String dateEstlm;
        private String customerType;
        private String nationalCd;
        private String legalId;
        private String shenaseRes;
        private List<EstelamAsliRows> estelamAsliRows;
        private String fname;
        private String lname;

        @Data
        @AllArgsConstructor
        @NoArgsConstructor
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class EstelamAsliRows {
            private String date;
            private String requestNum;
            private String bankCode;
            private String shobeCode;
            private String shobeName;
            private String requestType;
            private String dateSarResid;
            private String arzCode;
            private String amOriginal;
            private String amBenefit;
            private String amBedehiKol;
            private String amSarResid;
            private String amMoavagh;
            private String amMashkuk;
            private String amEltezam;
            private String amTahod;
            private String type;
            private String rsrcTamin;
            private String hadafAzDaryaft;
            private String placeCdMasraf;
            private String mainName;
            private String mainIdNo;

        }


    }
}
