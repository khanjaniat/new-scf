package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DigitalSignatureRegister {

    private String mobileNumber;

       private String nationalCode;


    private String postalCode;


    private String nationalCodeSerial;


    private String birthDate;


    private String name;

    private String family;

    private String address;

}
