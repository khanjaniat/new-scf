package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProviderBranchAccountResponseDTO {
    private BigDecimal providerBranchId;
    private String branchIban;
    private BigDecimal creditType;
    private BigDecimal status;
    private LocalDateTime createDate;
    private LocalDateTime modifyDate;
}
