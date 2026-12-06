package caspco.ir.scf.service.gam.person.api;

import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.person.*;
import caspco.ir.scf.service.api.ExternalApiCallService;
import caspco.ir.scf.service.schedule.OAuth2TokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class GamPersonClientImpl implements GamPersonClient {

    private final ExternalApiCallService externalApiCallService;
    private final OAuth2TokenService oAuth2TokenService;

    private final String BASE_URL = "http://api.gam.ir";

    @Override
    public Mono<GamBaseResponse<PersonData>> createPerson(GamCreatePersonRequest request) {
        try {
            String endpoint = "/1.0/createPerson";
            String url = BASE_URL.concat(endpoint);

            String accessToken = oAuth2TokenService.getAccessToken();

            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("Gam OAuth2 token is not available"));
            }

            Map<String, String> headers = prepareHeaders("DefaultTerminalId()","DefaultClientInfo()", "EfaultToken()", accessToken);

//            return externalApiCallService.postWithHeaders(url, request, headers);
            return null;

        } catch (Exception e) {
            log.error("log");
            return Mono.error(e);
        }
    }

    @Override
    public Mono<GamBaseResponse<PersonData>> updatePerson(GamRegisterPersonRequest request) {
        return null;
    }

    @Override
    public Mono<GamBaseResponse<GetPersonData>> getPerson(GamGetPersonRequest request) {
        return null;
    }

    private static Map<String, String> prepareHeaders(String terminalId, String clientInfo, String token, String accessToken) {

        Map<String, String> headers = new HashMap<>();
        headers.put("terminalId", terminalId);
        headers.put("clientInfo", clientInfo);
        headers.put("token", token);
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("Content-Type", MediaType.APPLICATION_JSON_VALUE);

        return headers;
    }
}
