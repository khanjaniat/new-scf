package caspco.ir.scf.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BouncedChequesByPersonInfoRequestDTO {
    private String nationalId;
    private int personType;
}
