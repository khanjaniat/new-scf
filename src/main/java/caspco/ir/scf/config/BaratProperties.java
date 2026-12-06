package caspco.ir.scf.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;


@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "barat.bankapi")
public class BaratProperties {

    private String url;
    

    private String privateKey;
    

    private String certificatePath;
}

