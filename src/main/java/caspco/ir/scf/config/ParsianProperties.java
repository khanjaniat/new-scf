package caspco.ir.scf.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;


@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "parsian.api")
public class ParsianProperties {

    private String tokenurl;
    private String serviceurl;

    private String clientsecret;

    private String clientid;

    private BigDecimal scftransferfee;


}

