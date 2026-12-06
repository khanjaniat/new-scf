package caspco.ir.scf.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class FinancialRequestListDTO {
    
    @NotEmpty(message = "لیست درخواست‌ها نمی‌تواند خالی باشد")
    @Valid
    private List<FinancialRequestDTO> items;
}

