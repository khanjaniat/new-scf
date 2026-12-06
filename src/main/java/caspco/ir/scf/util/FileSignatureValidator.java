package caspco.ir.scf.util;

import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;

import static caspco.ir.scf.exception.ExceptionLog.fmt;

/**
 * Validates uploaded file content via magic bytes (and a CSV text heuristic),
 * requiring consistency with the declared filename extension.
 */
public final class FileSignatureValidator {

    private static final String INVALID_FILE_MESSAGE = "فایل نامعتبر است یا نوع فایل مجاز نیست";
    private static final int CSV_PROBE_BYTES = 8192;
    private static final double CSV_MIN_PRINTABLE_RATIO = 0.85;

    private static final byte[] PDF_MAGIC = {'%', 'P', 'D', 'F'};
    private static final byte[] JPEG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MAGIC = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };
    private static final byte[] OLE_MAGIC = {
            (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0,
            (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1
    };
    private static final byte[] ZIP_LOCAL = {0x50, 0x4B, 0x03, 0x04};
    private static final byte[] ZIP_EMPTY = {0x50, 0x4B, 0x05, 0x06};
    private static final byte[] ZIP_SPANNED = {0x50, 0x4B, 0x07, 0x08};
    private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    private FileSignatureValidator() {
    }

    /**
     * Allows CSV / XLS / XLSX only. Rejects null or empty files.
     * Extension must match the detected content family.
     */
    public static void validateInvoiceSpreadsheet(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw invalid("validateInvoiceSpreadsheet empty file");
        }

        byte[] content = readBytes(file);
        String extension = extensionOf(file.getOriginalFilename());

        switch (extension) {
            case "csv" -> {
                if (!looksLikeCsv(content)) {
                    throw invalid(fmt("validateInvoiceSpreadsheet csv mismatch filename=%s",
                            file.getOriginalFilename()));
                }
            }
            case "xls" -> {
                if (!startsWith(content, OLE_MAGIC)) {
                    throw invalid(fmt("validateInvoiceSpreadsheet xls mismatch filename=%s",
                            file.getOriginalFilename()));
                }
            }
            case "xlsx" -> {
                if (!isZip(content)) {
                    throw invalid(fmt("validateInvoiceSpreadsheet xlsx mismatch filename=%s",
                            file.getOriginalFilename()));
                }
            }
            default -> throw invalid(fmt("validateInvoiceSpreadsheet unsupported extension=%s filename=%s",
                    extension, file.getOriginalFilename()));
        }
    }

    /**
     * Allows PDF, JPEG, PNG, DOC, DOCX, XLS, XLSX.
     * Null or empty files are skipped (optional transfer attachments).
     * Extension must match the detected content family.
     */
    public static void validateInvoiceAttachment(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return;
        }

        byte[] content = readBytes(file);
        String extension = extensionOf(file.getOriginalFilename());

        boolean ok = switch (extension) {
            case "pdf" -> startsWith(content, PDF_MAGIC);
            case "jpg", "jpeg" -> startsWith(content, JPEG_MAGIC);
            case "png" -> startsWith(content, PNG_MAGIC);
            case "doc", "xls" -> startsWith(content, OLE_MAGIC);
            case "docx", "xlsx" -> isZip(content);
            default -> false;
        };

        if (!ok) {
            throw invalid(fmt("validateInvoiceAttachment mismatch extension=%s filename=%s",
                    extension, file.getOriginalFilename()));
        }
    }

    private static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new BaseException(
                    INVALID_FILE_MESSAGE,
                    ErrorCode.INVALID_REQUEST.getCode(),
                    e,
                    fmt("FileSignatureValidator readBytes filename=%s", file.getOriginalFilename()));
        }
    }

    private static String extensionOf(String filename) {
        if (filename == null || filename.isBlank()) {
            return "";
        }
        String normalized = filename.trim().toLowerCase(Locale.ROOT);
        int slash = Math.max(normalized.lastIndexOf('/'), normalized.lastIndexOf('\\'));
        if (slash >= 0) {
            normalized = normalized.substring(slash + 1);
        }
        int dot = normalized.lastIndexOf('.');
        if (dot < 0 || dot == normalized.length() - 1) {
            return "";
        }
        return normalized.substring(dot + 1);
    }

    private static boolean isZip(byte[] content) {
        return startsWith(content, ZIP_LOCAL)
                || startsWith(content, ZIP_EMPTY)
                || startsWith(content, ZIP_SPANNED);
    }

    /**
     * CSV has no magic bytes: accept if the leading probe has no NUL and is mostly printable/UTF-8
     * (UTF-8 BOM allowed).
     */
    private static boolean looksLikeCsv(byte[] content) {
        if (content == null || content.length == 0) {
            return false;
        }

        int offset = 0;
        if (startsWith(content, UTF8_BOM)) {
            offset = UTF8_BOM.length;
            if (offset >= content.length) {
                return false;
            }
        }

        int end = Math.min(content.length, offset + CSV_PROBE_BYTES);
        int checked = end - offset;
        if (checked <= 0) {
            return false;
        }

        int printable = 0;
        for (int i = offset; i < end; i++) {
            int b = content[i] & 0xFF;
            if (b == 0) {
                return false;
            }
            if (isCsvAllowedByte(b)) {
                printable++;
            }
        }

        return ((double) printable / (double) checked) >= CSV_MIN_PRINTABLE_RATIO;
    }

    private static boolean isCsvAllowedByte(int b) {
        // Tab, LF, CR, and printable ASCII
        if (b == 0x09 || b == 0x0A || b == 0x0D) {
            return true;
        }
        if (b >= 0x20 && b <= 0x7E) {
            return true;
        }
        // High bytes: treat as possible UTF-8 / extended text (not binary control)
        return b >= 0x80;
    }

    private static boolean startsWith(byte[] content, byte[] magic) {
        if (content == null || content.length < magic.length) {
            return false;
        }
        for (int i = 0; i < magic.length; i++) {
            if (content[i] != magic[i]) {
                return false;
            }
        }
        return true;
    }

    private static BaseException invalid(String logDetail) {
        return new BaseException(
                INVALID_FILE_MESSAGE,
                ErrorCode.INVALID_REQUEST.getCode(),
                logDetail);
    }
}
