package caspco.ir.scf.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;


@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "iec.ipg")
public class IecProperties {

    private String url;
    private String urlApi;
    private String termianlNo;
    private String merchantNo;
    private String key;
    private BigDecimal govamount;
    private String callBack;
    private String sfcPaymanetResult;

}

