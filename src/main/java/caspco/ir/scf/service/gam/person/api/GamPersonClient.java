package caspco.ir.scf.service.gam.person.api;

import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.person.*;
import reactor.core.publisher.Mono;

public interface GamPersonClient {

    Mono<GamBaseResponse<PersonData>> createPerson(GamCreatePersonRequest request);
    Mono<GamBaseResponse<PersonData>> updatePerson(GamRegisterPersonRequest request);
    Mono<GamBaseResponse<GetPersonData>> getPerson(GamGetPersonRequest request);
}
