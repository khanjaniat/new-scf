package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanyAccountsDTO {
    private BigDecimal bankAccountsId;
    private BigDecimal companyId;
    private String name;
    private String iban;
    private String accountNumber;
    private BigDecimal isPrimary;
    private BigDecimal status;
    private BigDecimal cif;
    private String shahabCode;
}
