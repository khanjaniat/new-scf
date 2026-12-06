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
public class UserSelectionDTO {
    private BigDecimal userId;
    private String username;
    private String companyName;
    private BigDecimal companyId;
    private String nationalId;
    private String roleName;
}

