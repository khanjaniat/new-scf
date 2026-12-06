package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RealCompanyBusinessDataResponse {
    private String businessName;
    private String areaActivity;
    private String bankAccount;
    private String phone;
    private String email;
    private String address;
    private String postalCode;
    private String website;
    private String fax;
    private Boolean isBankCustomer;
    private String businessLicenseBase64;
}
