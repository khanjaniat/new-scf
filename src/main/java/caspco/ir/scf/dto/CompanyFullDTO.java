package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanyFullDTO {
    private BigDecimal companyId;
    private String name;
    private String customeName;
    private String enName;
    private String nationalId;
    private LocalDateTime createDate;
    private LocalDateTime modifyDate;
    private String companyType;  // String for JSON compatibility
    private String registerId;
    private int status;
    private String phone;
    private String email;
    private String address;
    private BigDecimal birthCityCode;
    private String birthdate;
    private String registrationDate;
    private BigDecimal registrationCityCode;
    private String postalCode;
    private String genderType;
    private int isProvider;
    private String website;
    private String fax;
    private BigDecimal bussinessIsComplete;
    private BigDecimal signatureIsComplete;
    private BigDecimal bankIsComplete;
    private BigDecimal isBankCustomer;
}
