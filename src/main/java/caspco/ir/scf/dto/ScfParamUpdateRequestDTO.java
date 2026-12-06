package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScfParamUpdateRequestDTO {

    @NotNull(message = "شناسه پارامتر الزامی است")
    private Long id;

    @Size(max = 512, message = "مقدار پارامتر حداکثر ۵۱۲ کاراکتر است")
    private String value;

    @NotNull(message = "وضعیت فعال بودن پارامتر الزامی است")
    private Integer isEnable;

    @Size(max = 500, message = "توضیحات پارامتر حداکثر ۵۰۰ کاراکتر است")
    private String description;
}
