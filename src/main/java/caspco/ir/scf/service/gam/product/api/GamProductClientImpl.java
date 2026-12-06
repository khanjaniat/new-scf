package caspco.ir.scf.service.gam.product.api;

import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.product.InstituteCreditData;
import caspco.ir.scf.service.api.ExternalApiCallService;
import caspco.ir.scf.service.schedule.OAuth2TokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;


@Slf4j
@Service
@RequiredArgsConstructor
public class GamProductClientImpl implements GamProductClient {

    private final ExternalApiCallService externalApiCallService;
    private final OAuth2TokenService oAuth2TokenService;

    private final String BASE_URL = "http://api.ir";

    @Override
    public Mono<GamBaseResponse<InstituteCreditData>> getInstituteCredit() {
        try {
            final String endpoint = "/1.0/product/institute-credit";

            final String url = BASE_URL.concat(endpoint);

            String accessToken = oAuth2TokenService.getAccessToken();

            if (accessToken == null || accessToken.isEmpty()) {
                return Mono.error(new RuntimeException("Gam OAuth2 token is not available"));
            }

//            return externalApiCallService.postWithHeaders(url, request, headers);
            return null;

        } catch (Exception e) {
            log.error("log");
            return Mono.error(e);
        }
    }
}
