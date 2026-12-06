package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class CivilRegistryCompelteRequest {


    @NotBlank(message = "کد ملی الزامی میباشد")
    @Pattern(regexp = "^\\d{10}$", message = "کد ملی 10 رقم می باشد")
    private String nationalCode;

    @NotBlank(message = "تاریخ تولد الزامی میباشد")
    @Pattern(regexp = "^\\d{8}$",
            message = "تاریخ تولد 8 رقم می باشد")
    private String birthDate;

    @NotBlank(message = "نام الزامی میباشد")
    private String name;

    @NotBlank(message = "نام خانوادگی الزامی میباشد")
    private String family;

    @NotBlank(message = "نام پدر الزامی میباشد")
    private String fatherName;

    @NotBlank(message = "سری شناسنامه الزامی میباشد")
    private String shenasnameSeri;

    @NotBlank(message = "شماره شناسنامه الزامی میباشد")
    private String shenasnameNo;

    @NotBlank(message = "سریال شناسنامه الزامی میباشد")
    private String shenasnameSerial;



    private int gender;

    private int birthCityCode;


    private int birthRigisterCityCode;


    @NotBlank(message = "تاریخ ثبت تولد الزامی میباشد")
    @Pattern(regexp = "^\\d{8}$",
            message = "تاریخ  ثبت تولد 8 رقم می باشد")

    private String birthRegisterDate;

}

