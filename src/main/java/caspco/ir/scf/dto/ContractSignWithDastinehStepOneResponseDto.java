package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractSignWithDastinehStepOneResponseDto {


    private BigDecimal financingRequestsId;

    private String digest;

    private BigDecimal signatureId;

    private String formattedTimestamp;
    private String ownName;
}
