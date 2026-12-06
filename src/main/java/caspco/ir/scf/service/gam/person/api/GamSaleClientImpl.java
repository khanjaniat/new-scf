package caspco.ir.scf.service.gam.person.api;

import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.person.GamCreateSaleRequest;
import caspco.ir.scf.dto.gam.person.GamGetSaleRequest;
import caspco.ir.scf.dto.gam.person.SaleData;
import caspco.ir.scf.service.api.ExternalApiCallService;
import caspco.ir.scf.service.schedule.OAuth2TokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Slf4j
@Service
@RequiredArgsConstructor
public class GamSaleClientImpl implements GamSaleClient {

    private final ExternalApiCallService externalApiCallService;
    private final OAuth2TokenService oAuth2TokenService;

    @Override
    public Mono<GamBaseResponse<SaleData>> createSale(GamCreateSaleRequest request) {
        return null;
    }

    @Override
    public Mono<GamBaseResponse<SaleData>> getSale(GamGetSaleRequest request) {
        return null;
    }
}
