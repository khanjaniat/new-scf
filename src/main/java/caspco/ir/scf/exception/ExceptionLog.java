package caspco.ir.scf.exception;

/**
 * Builds a single-line context string for {@link BaseException} logging.
 */
public final class ExceptionLog {

    private ExceptionLog() {
    }

    public static String fmt(String format, Object... args) {
        return String.format(format, args);
    }
}
