package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CivilRegisterResponseDTO {
    private String name;
    private String family;
    private String fatherName;
    private String shenasnameSeri;
    private String shenasnameNo;
    private String shenasnameSerial;
    private String birthDate;
    private int gender;
    private int deathStatus;
}
