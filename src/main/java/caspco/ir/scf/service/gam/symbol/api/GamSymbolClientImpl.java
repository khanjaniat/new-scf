package caspco.ir.scf.service.gam.symbol.api;


import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.symbol.*;
import caspco.ir.scf.service.api.ExternalApiCallService;
import caspco.ir.scf.service.schedule.OAuth2TokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Slf4j
@Service
@RequiredArgsConstructor
public class GamSymbolClientImpl implements GamSymbolClient {

    private final ExternalApiCallService externalApiCallService;
    private final OAuth2TokenService oAuth2TokenService;

    private final String BASE_URL = "https://api.ir";

    @Override
    public Mono<GamBaseResponse<SymbolData>> createSymbol(GamCreateSymbolRequest request) {
        return null;
    }

    @Override
    public Mono<GamBaseResponse<SymbolData>> updateSymbol(GamClientUpdateSymbolRequest request) {
        return null;
    }

    @Override
    public Mono<GamBaseResponse<SymbolData>> deleteSymbol(GamDeleteSymbolRequest request) {
        return null;
    }

    @Override
    public Mono<GamBaseResponse<SymbolData>> getSymbol(GamFetchSymbolRequest request) {
        return null;
    }
}
