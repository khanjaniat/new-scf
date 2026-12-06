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
public class GetDepositsResponse {

    @JsonProperty("depositBeans")
    private List<DepositBean> depositBeans;

    @JsonProperty("totalRecord")
    private Integer totalRecord;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DepositBean {

        @JsonProperty("availableBalance")
        private Long availableBalance;

        @JsonProperty("balance")
        private Long balance;

        @JsonProperty("blockedAmount")
        private Long blockedAmount;

        @JsonProperty("branchCode")
        private String branchCode;

        @JsonProperty("branchName")
        private String branchName;

        @JsonProperty("currency")
        private String currency;

        @JsonProperty("depositNumber")
        private String depositNumber;

        @JsonProperty("depositStatus")
        private String depositStatus;

        @JsonProperty("depositTitle")
        private String depositTitle;

        @JsonProperty("expireDate")
        private String expireDate;

        @JsonProperty("group")
        private String group;

        @JsonProperty("inaugurationDate")
        private String inaugurationDate;

        @JsonProperty("maximumBalance")
        private Long maximumBalance;

        @JsonProperty("minimumBalance")
        private Long minimumBalance;

        @JsonProperty("owner")
        private String owner;

        @JsonProperty("personality")
        private String personality;

        @JsonProperty("signature")
        private String signature;

        @JsonProperty("supportDepositNumber")
        private String supportDepositNumber;

        @JsonProperty("withdrawalOption")
        private String withdrawalOption;

        @JsonProperty("owners")
        private String owners;

        @JsonProperty("dayOfDepositInterest")
        private String dayOfDepositInterest;

        @JsonProperty("lotusFlag")
        private Boolean lotusFlag;

        @JsonProperty("iban")
        private String iban;

        @JsonProperty("sayahCode")
        private String sayahCode;

        @JsonProperty("businessAccountStatus")
        private String businessAccountStatus;

        @JsonProperty("hasCard")
        private Boolean hasCard;

        @JsonProperty("hasReferenceSettlement")
        private Boolean hasReferenceSettlement;

        @JsonProperty("reject")
        private Boolean reject;

        @JsonProperty("status")
        private String status;

        @JsonProperty("dormant")
        private Boolean dormant;
    }
}
