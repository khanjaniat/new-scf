package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanySignatureResponseDTO {
    private BigDecimal companySignatureId;
    private BigDecimal conditionId;
    private BigDecimal clientId;
    private String nationalCode;
    private String clientName;
    private BigDecimal status;
    private BigDecimal place;
    private BigDecimal signNeedNo;
    private BigDecimal stamp;

    private String mobile;
    private String postalcode;
    private String nationalCodeSerial;
    private String birthDate;
    private String name;
    private String family;
    private Boolean iscomplete;


}
