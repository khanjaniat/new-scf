package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanyListItemDTO {
    private BigDecimal companyId;
    private String name;
    private String customeName;
    private String enName;
    private String nationalId;
    private String companyType;
    private int status;
    private String phone;
    private String email;
    private String address;
    private String postalCode;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createDate;


    private String registerId;
    private BigDecimal birthCityCode;
    private String birthDate;
    private BigDecimal registrationCityCode;
    private String genderType;
    private String webSite;
    private String fax;
    private BigDecimal bussinessIscomplete;
    private BigDecimal signatureIscomplete;
    private BigDecimal bankIscomplete;
    private int isProvider;
}
