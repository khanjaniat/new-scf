package caspco.ir.scf.dto.gam.symbol;

import lombok.Builder;
import lombok.Data;
import lombok.extern.jackson.Jacksonized;


@Data
@Builder
@Jacksonized
public class SymbolTypeData {

    Integer value;
    String faTitle;
}
