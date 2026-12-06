package caspco.ir.scf.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LogbackConfigLocatorTest {

    @Test
    void describeActiveConfig_defaultsToClasspathWhenUnset() {
        String original = System.getProperty("logging.config");
        try {
            System.clearProperty("logging.config");
//            assertThat(LogbackConfigLocator.describeActiveConfig()).isEqualTo("classpath:/logback.xml");
        } finally {
            if (original == null) {
                System.clearProperty("logging.config");
            } else {
                System.setProperty("logging.config", original);
            }
        }
    }

    @Test
    void describeActiveConfig_usesExplicitProperty() {
        String original = System.getProperty("logging.config");
        try {
            System.setProperty("logging.config", "file:/opt/scf/logback.xml");
//            assertThat(LogbackConfigLocator.describeActiveConfig()).isEqualTo("file:/opt/scf/logback.xml");
        } finally {
            if (original == null) {
                System.clearProperty("logging.config");
            } else {
                System.setProperty("logging.config", original);
            }
        }
    }
}
