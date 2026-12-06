//package caspco.ir.scf.config;
//
//import java.net.URI;
//import java.nio.file.Files;
//import java.nio.file.Path;
//import java.nio.file.Paths;
//
///**
// * Prefer logback.xml beside the runnable JAR; otherwise Spring Boot uses classpath logback.xml.
// * Explicit -Dlogging.config or LOGGING_CONFIG env always wins.
// */
//public final class LogbackConfigLocator {
//
//    private static final String LOGGING_CONFIG_PROPERTY = "logging.config";
//    private static final String LOGGING_CONFIG_ENV = "LOGGING_CONFIG";
//    private static final String EXTERNAL_FILE_NAME = "logback.xml";
//
//    private LogbackConfigLocator() {
//    }
//
//    public static void applyExternalConfigIfPresent() {
//        if (hasExplicitLoggingConfig()) {
//            return;
//        }
//
//        Path external = locateBesideApplicationHome(EXTERNAL_FILE_NAME);
//        if (external != null) {
//            System.setProperty(LOGGING_CONFIG_PROPERTY, external.toAbsolutePath().toUri().toString());
//        }
//    }
//
//    public static String describeActiveConfig() {
//        String property = System.getProperty(LOGGING_CONFIG_PROPERTY);
//        if (property != null && !property.isBlank()) {
//            return property;
//        }
//        String env = System.getenv(LOGGING_CONFIG_ENV);
//        if (env != null && !env.isBlank()) {
//            return env;
//        }
//        return "classpath:/logback.xml";
//    }
//
//    static Path locateBesideApplicationHome(String fileName) {
//        Path candidate = applicationHome().resolve(fileName);
//        return Files.isRegularFile(candidate) ? candidate.toAbsolutePath().normalize() : null;
//    }
//
//    private static boolean hasExplicitLoggingConfig() {
//        String property = System.getProperty(LOGGING_CONFIG_PROPERTY);
//        if (property != null && !property.isBlank()) {
//            return true;
//        }
//        String env = System.getenv(LOGGING_CONFIG_ENV);
//        return env != null && !env.isBlank();
//    }
//
//    private static Path applicationHome() {
//        try {
//            URI location = LogbackConfigLocator.class.getProtectionDomain()
//                    .getCodeSource()
//                    .getLocation()
//                    .toURI();
//            Path path = Paths.get(location);
//            if (Files.isRegularFile(path)) {
//                Path parent = path.getParent();
//                return parent != null ? parent : Paths.get(".").toAbsolutePath().normalize();
//            }
//            return path.toAbsolutePath().normalize();
//        } catch (Exception ignored) {
//            return Paths.get(".").toAbsolutePath().normalize();
//        }
//    }
//}
