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
public class RegistrationCompletionStatusDTO {

    private BigDecimal userId;
    private BigDecimal companyId;


    private BigDecimal userIsComplete;


    private BigDecimal bussinessIsComplete;


    private BigDecimal signatureIsComplete;


    private BigDecimal bankIsComplete;


    private String currentStep;

    private boolean registrationComplete;
}
