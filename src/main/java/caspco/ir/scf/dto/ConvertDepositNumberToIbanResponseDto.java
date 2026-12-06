package caspco.ir.scf.dto;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ConvertDepositNumberToIbanResponseDto {
    private String iban;
    private String depositOwnerName;
    private String firstName;
    private String lastName;
}
