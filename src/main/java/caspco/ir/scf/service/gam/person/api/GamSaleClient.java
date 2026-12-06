package caspco.ir.scf.service.gam.person.api;

import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.person.GamCreateSaleRequest;
import caspco.ir.scf.dto.gam.person.GamGetSaleRequest;
import caspco.ir.scf.dto.gam.person.SaleData;
import reactor.core.publisher.Mono;

public interface GamSaleClient {

    Mono<GamBaseResponse<SaleData>> createSale(GamCreateSaleRequest request);
    Mono<GamBaseResponse<SaleData>> getSale(GamGetSaleRequest request);
}
