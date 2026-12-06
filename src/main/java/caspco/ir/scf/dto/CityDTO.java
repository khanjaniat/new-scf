package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CityDTO {
    private BigDecimal cityId;
//    private BigDecimal provinceId;
//    private String cityCode;
    private String cityName;
    private BigDecimal isEnable;
}

