package caspco.ir.scf.service.gam.symbol.api;

import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.symbol.*;
import reactor.core.publisher.Mono;

public interface GamSymbolClient {

    Mono<GamBaseResponse<SymbolData>> createSymbol(GamCreateSymbolRequest request);
    Mono<GamBaseResponse<SymbolData>> updateSymbol(GamClientUpdateSymbolRequest request);
    Mono<GamBaseResponse<SymbolData>> deleteSymbol(GamDeleteSymbolRequest request);
    Mono<GamBaseResponse<SymbolData>> getSymbol(GamFetchSymbolRequest request);
}
