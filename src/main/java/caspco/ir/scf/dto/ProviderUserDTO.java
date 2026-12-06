package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProviderUserDTO {
    private BigDecimal userId;
    private String nationalCode;
    private BigDecimal roleId;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime lastLoginDate;
    private String name;
    private String family;

    // Company information
    private BigDecimal companyId;
    private String companyName;
    private String companyEnName;
    private String companyNationalId;
    private CompanyType companyType;
    private int companyTypeId;
    private BigDecimal isActive;
    private BigDecimal isLock;





}

