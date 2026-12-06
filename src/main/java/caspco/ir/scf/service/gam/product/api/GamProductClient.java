package caspco.ir.scf.service.gam.product.api;

import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.product.InstituteCreditData;
import reactor.core.publisher.Mono;

public interface GamProductClient {

    Mono<GamBaseResponse<InstituteCreditData>> getInstituteCredit();
}
