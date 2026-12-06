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
public class LegalCompanyBusinessDataResponse {
    private String businessName;
    private String areaActivity;
    private String bankAccount;
    private String phone;
    private String registerNo;
    private String email;
    private String address;
    private String postalCode;
    private String website;
    private String fax;
    private BigDecimal cityCode;
    private String birthDate;
    private Boolean isBankCustomer;
    private String officialNewspaperBase64;
}
