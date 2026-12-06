package caspco.ir.scf.dto;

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
public class UserCompleteDTO {
    private BigDecimal userId;
    private String nationalCode;
    private BigDecimal roleId;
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
    private BigDecimal activeMenu;
    private BigDecimal userIsComplete;
    private BigDecimal bussinessIsComplete;
    private BigDecimal signatureIsComplete;
    private BigDecimal bankIsComplete;
    private BigDecimal isBankCustomer;
    private BigDecimal needChangePassword;

    // Notifications for this user (company-wide or user-specific)
    private List<NotificationDTO> notifications;

}

