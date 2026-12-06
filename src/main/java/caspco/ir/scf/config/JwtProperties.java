package caspco.ir.scf.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "jwt.secret")
@Data
public class JwtProperties {
    private String key;
    private long tokenTime;
    private long refreshTokenTime;
}

