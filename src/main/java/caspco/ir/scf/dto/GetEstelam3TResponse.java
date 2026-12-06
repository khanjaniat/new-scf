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
public class GetEstelam3TResponse {

    private List<Estelam3TPersonInfoResult> estelam3TPersonInfoResult;
    private TrackingInfo trackingInfo;
    private ServiceStatus serviceStatus;
    private Long responseTime;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ServiceStatus {
        private String message;
        private String status;

    }
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TrackingInfo {

        private String requestTime;
        private String responseTime;
        private String conversationId;
        private String signature;


    }




    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Estelam3TPersonInfoResult {
        private String nin;
        private String name;
        private String family;
        private String fatherName;
        private String shenasnameSeri;
        private int shenasnameNo;
        private int shenasnameSerial;
        private int birthDate;
        private int gender;
        private int deathStatus;
        private int officeCode;
        private String officeName;
        private int bookNo;
        private int bookRow;
        private String message;
        private String exceptionMessage;
        private String deathDate;


    }

}
