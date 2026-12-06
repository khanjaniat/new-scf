package caspco.ir.scf.service.gam.person.service;


import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.person.GamGetPersonRequest;
import caspco.ir.scf.dto.gam.person.GetPersonData;
import caspco.ir.scf.service.gam.person.api.GamPersonClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class GamPersonCreationService {

    private final GamPersonClient gamPersonClient;

    public GetPersonData getPerson(GamGetPersonRequest request) {

        GamBaseResponse<GetPersonData> gamBaseResponse = gamPersonClient.getPerson(request).block();

        if (Objects.isNull(gamBaseResponse)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Person not found");
        }

        return gamBaseResponse.getData();
    }
}
