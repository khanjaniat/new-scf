package caspco.ir.scf;

//import caspco.ir.scf.config.LogbackConfigLocator;
import caspco.ir.scf.service.WorkflowService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.math.BigDecimal;

@SpringBootApplication
@EnableScheduling
@EnableAsync
@EnableDiscoveryClient
@Slf4j
public class ScfApplication {

    private static String versionNo="2026/08/26 1.0.48";
    private static long startTime;



    public static void main(String[] args) {
//        LogbackConfigLocator.applyExternalConfigIfPresent();
        startTime = System.currentTimeMillis();
        log.error("=========================================");
        log.error("Starting Supply Chain Finance Application");
        log.error("=========================================");
        SpringApplication.run(ScfApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        long startupTime = System.currentTimeMillis() - startTime;
        log.error("=========================================");
        log.error("Application started successfully! Application version is {} ", versionNo);
//        log.error("Logging config: {}", LogbackConfigLocator.describeActiveConfig());
        log.error("Startup time: {} ms ({} seconds)", startupTime, String.format("%.2f", startupTime / 1000.0));
        log.error("=========================================");




    }
}
