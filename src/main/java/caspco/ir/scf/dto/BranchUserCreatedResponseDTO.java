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
public class BranchUserCreatedResponseDTO {
    private BigDecimal userId;
    private String username;
    private String mobile;
    private String nationalCode;
    private String name;
    private String family;
    private BigDecimal companyId;
    private BigDecimal roleId;
    private BigDecimal isSignature;
    private BigDecimal isActive;
}
