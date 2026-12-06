package caspco.ir.scf.dto;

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
public class PendingRequestsByTypeResponseDTO {


    private List<RequestTypeGroup> groups;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RequestTypeGroup {
        private String requestTypeKey;
        private BigDecimal creditTypeId;
        private String creditTypeName;
        private String creditTypeEname;
        private String subActionType;
        private String pendingForRole;
        private List<PendingFinancingRequestDTO> items;
    }
}
