package caspco.ir.scf.dto.gam.symbol;


import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

@Value
@Builder
@Jacksonized
public class GamFetchSymbolRequest {

    @Size(min = 8, max = 8)
    String symbol;

    @Size(min = 4, max = 4)
    Integer number;

    @Size(min = 1, max = 1)
    Integer type;
}
