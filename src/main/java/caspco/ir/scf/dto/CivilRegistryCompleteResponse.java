package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CivilRegistryCompleteResponse {
    private String nationalCode;
    private String birthDate;
    private String name;
    private String family;
    private String fatherName;
    private String shenasnameSeri;
    private String shenasnameNo;
    private String shenasnameSerial;
    private int gender;
    private int birthCityCode;
    private int birthRigisterCityCode;
    private String birthRegisterDate;
}
