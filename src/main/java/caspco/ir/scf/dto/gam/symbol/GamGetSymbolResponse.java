package caspco.ir.scf.dto.gam.symbol;


import lombok.Getter;
import lombok.experimental.SuperBuilder;
import lombok.extern.jackson.Jacksonized;


@SuperBuilder
@Jacksonized
@Getter
public class GamGetSymbolResponse extends SymbolData {

    private Long symbolId;
    private String symbolStatus;
    private String symbol;
    private String symbolType;
}