package caspco.ir.scf.dto;

import caspco.ir.scf.model.type.IssuerPaidStatus;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SetSettelRequestDTO {

    private BigDecimal financingRequestId;

    private String sepamCode;

    private IssuerPaidStatus issuerPaidStatus;
}
