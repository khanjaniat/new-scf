package caspco.ir.scf.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "monitoring.auth")
public class MonitoringProperties {

    private String username = "monitor";
    private String password = "change-me-in-production";
}
