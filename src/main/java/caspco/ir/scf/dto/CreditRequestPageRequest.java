package caspco.ir.scf.dto;

import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreditRequestPageRequest {
    

    private Long status;
    

    @Min(value = 0, message = "شماره صفحه باید 0 یا بیشتر باشد")
    @Builder.Default
    private int page = 0;
    

    @Min(value = 1, message = "اندازه باید 1 یا بیشتر باشد")
    @Builder.Default
    private int size = 10;
    

    @Builder.Default
    private String sortBy = "createDate";
    

    @Builder.Default
    private String sortDir = "DESC";
}

