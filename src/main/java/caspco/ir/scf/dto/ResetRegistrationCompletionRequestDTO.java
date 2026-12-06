package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResetRegistrationCompletionRequestDTO {


    private boolean resetUserComplete;

    private boolean resetBusinessComplete;


    private boolean resetSignatureComplete;


    private boolean resetBankComplete;
}
