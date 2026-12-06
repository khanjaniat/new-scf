package caspco.ir.scf.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "eghtesadodarai.bankapi")
public class EghtesadodaraiProperties {

    private String baseUrl;

    private String defaultTerminalId;

    private String defaultClientInfo;

    private String defaultPid;
    private String efaultToken;
}

