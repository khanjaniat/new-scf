package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanyResponseDTO {

    private String companyName;
    private String companyCustomeName;
    private BigDecimal companyId;
    private BigDecimal bussinessIsComplete;
    private BigDecimal signatureIsComplete;
    private BigDecimal bankIsComplete;
    private BigDecimal isBankCustomer;


}
