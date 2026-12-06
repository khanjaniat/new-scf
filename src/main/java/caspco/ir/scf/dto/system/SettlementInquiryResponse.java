package caspco.ir.scf.dto.system;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SettlementInquiryResponse {

    private String requestId;
    private OffsetDateTime generatedAt;
    private BaratInfo barat;
    private List<BeneficiaryInfo> beneficiaries;
    private boolean eligibleForSettlement;
    private List<String> rejectionReasons;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BaratInfo {

        private String baratCode;
        private String amountRial;
        private String remainingAmountRial;
        private String dueDate;
        private String status;
        private IssuerInfo issuer;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class IssuerInfo {

        private String customerType;
        private String nationalId;
        private String name;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BeneficiaryInfo {

        private String beneficiaryId;
        private String customerType;
        private String nationalId;
        private String fullName;
        private String iban;
        private String amountRial;
        @JsonInclude(JsonInclude.Include.ALWAYS)
        private String transferCode;
        @JsonInclude(JsonInclude.Include.ALWAYS)
        private String discountCode;
        private boolean isParsianBank;
    }
}
