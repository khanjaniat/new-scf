package caspco.ir.scf.util;

import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileSignatureValidatorTest {

    private static final byte[] PDF_HEADER = {'%', 'P', 'D', 'F', '-', '1', '.', '4'};
    private static final byte[] JPEG_HEADER = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
    private static final byte[] PNG_HEADER = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D
    };
    private static final byte[] OLE_HEADER = {
            (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0,
            (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1,
            0x00, 0x00, 0x00, 0x00
    };
    private static final byte[] ZIP_LOCAL_HEADER = {0x50, 0x4B, 0x03, 0x04, 0x00, 0x00};
    private static final byte[] ZIP_EMPTY_HEADER = {0x50, 0x4B, 0x05, 0x06, 0x00, 0x00};
    private static final byte[] ZIP_SPANNED_HEADER = {0x50, 0x4B, 0x07, 0x08, 0x00, 0x00};
    private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final String INVALID_FILE_MESSAGE = "فایل نامعتبر است یا نوع فایل مجاز نیست";

    @Test
    void validateInvoiceSpreadsheet_acceptsUtf8Csv() {
        MockMultipartFile file = multipart("invoice.csv", "text/csv", "name,amount\nfoo,100\n".getBytes());

        assertThatCode(() -> FileSignatureValidator.validateInvoiceSpreadsheet(file))
                .doesNotThrowAnyException();
    }

    @Test
    void validateInvoiceSpreadsheet_acceptsCsvWithUtf8Bom() {
        byte[] content = concat(UTF8_BOM, "col1,col2\n1,2\n".getBytes());
        MockMultipartFile file = multipart("invoice.csv", "text/csv", content);

        assertThatCode(() -> FileSignatureValidator.validateInvoiceSpreadsheet(file))
                .doesNotThrowAnyException();
    }

    @Test
    void validateInvoiceSpreadsheet_acceptsOleXls() {
        MockMultipartFile file = multipart("invoice.xls", "application/vnd.ms-excel", OLE_HEADER);

        assertThatCode(() -> FileSignatureValidator.validateInvoiceSpreadsheet(file))
                .doesNotThrowAnyException();
    }

    @Test
    void validateInvoiceSpreadsheet_acceptsZipXlsx() {
        MockMultipartFile file = multipart(
                "invoice.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                ZIP_LOCAL_HEADER);

        assertThatCode(() -> FileSignatureValidator.validateInvoiceSpreadsheet(file))
                .doesNotThrowAnyException();
    }

    @Test
    void validateInvoiceSpreadsheet_rejectsEmptyFile() {
        MockMultipartFile file = multipart("invoice.csv", "text/csv", new byte[0]);

        assertThatThrownBy(() -> FileSignatureValidator.validateInvoiceSpreadsheet(file))
                .isInstanceOf(BaseException.class)
                .hasMessage(INVALID_FILE_MESSAGE)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST.getCode());
    }

    @Test
    void validateInvoiceSpreadsheet_rejectsNullFile() {
        assertThatThrownBy(() -> FileSignatureValidator.validateInvoiceSpreadsheet(null))
                .isInstanceOf(BaseException.class)
                .hasMessage(INVALID_FILE_MESSAGE)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST.getCode());
    }

    @Test
    void validateInvoiceSpreadsheet_rejectsCsvWithEarlyNulByte() {
        byte[] content = new byte[]{'a', ',', 'b', 0x00, 'c'};
        MockMultipartFile file = multipart("invoice.csv", "text/csv", content);

        assertThatThrownBy(() -> FileSignatureValidator.validateInvoiceSpreadsheet(file))
                .isInstanceOf(BaseException.class)
                .hasMessage(INVALID_FILE_MESSAGE)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST.getCode());
    }

    @Test
    void validateInvoiceSpreadsheet_rejectsBinaryContentAsCsv() {
        byte[] binary = new byte[64];
        for (int i = 0; i < binary.length; i++) {
            binary[i] = (byte) (0x01 + (i % 8));
        }
        MockMultipartFile file = multipart("invoice.csv", "text/csv", binary);

        assertThatThrownBy(() -> FileSignatureValidator.validateInvoiceSpreadsheet(file))
                .isInstanceOf(BaseException.class)
                .hasMessage(INVALID_FILE_MESSAGE);
    }

    @Test
    void validateInvoiceSpreadsheet_rejectsPdfBytesNamedXlsx() {
        MockMultipartFile file = multipart(
                "invoice.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                PDF_HEADER);

        assertThatThrownBy(() -> FileSignatureValidator.validateInvoiceSpreadsheet(file))
                .isInstanceOf(BaseException.class)
                .hasMessage(INVALID_FILE_MESSAGE);
    }

    @Test
    void validateInvoiceSpreadsheet_rejectsUnsupportedExtension() {
        MockMultipartFile file = multipart("invoice.pdf", "application/pdf", PDF_HEADER);

        assertThatThrownBy(() -> FileSignatureValidator.validateInvoiceSpreadsheet(file))
                .isInstanceOf(BaseException.class)
                .hasMessage(INVALID_FILE_MESSAGE);
    }

    @Test
    void validateInvoiceAttachment_acceptsPdfJpegPngOleAndZipWithMatchingExtensions() {
        assertAttachmentAccepted("doc.pdf", "application/pdf", PDF_HEADER);
        assertAttachmentAccepted("photo.jpg", "image/jpeg", JPEG_HEADER);
        assertAttachmentAccepted("photo.jpeg", "image/jpeg", JPEG_HEADER);
        assertAttachmentAccepted("image.png", "image/png", PNG_HEADER);
        assertAttachmentAccepted("legacy.doc", "application/msword", OLE_HEADER);
        assertAttachmentAccepted("legacy.xls", "application/vnd.ms-excel", OLE_HEADER);
        assertAttachmentAccepted("modern.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", ZIP_LOCAL_HEADER);
        assertAttachmentAccepted("modern.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ZIP_LOCAL_HEADER);
        assertAttachmentAccepted("empty-archive.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ZIP_EMPTY_HEADER);
        assertAttachmentAccepted("spanned-archive.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ZIP_SPANNED_HEADER);
    }

    @Test
    void validateInvoiceAttachment_skipsNullAndEmptyFiles() {
        assertThatCode(() -> FileSignatureValidator.validateInvoiceAttachment(null))
                .doesNotThrowAnyException();
        assertThatCode(() -> FileSignatureValidator.validateInvoiceAttachment(
                multipart("skipped.pdf", "application/pdf", new byte[0])))
                .doesNotThrowAnyException();
    }

    @Test
    void validateInvoiceAttachment_rejectsPdfBytesNamedXlsx() {
        MockMultipartFile file = multipart(
                "attachment.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                PDF_HEADER);

        assertThatThrownBy(() -> FileSignatureValidator.validateInvoiceAttachment(file))
                .isInstanceOf(BaseException.class)
                .hasMessage(INVALID_FILE_MESSAGE)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST.getCode());
    }

    @Test
    void validateInvoiceAttachment_rejectsUnsupportedExtension() {
        MockMultipartFile file = multipart("script.exe", "application/octet-stream", PDF_HEADER);

        assertThatThrownBy(() -> FileSignatureValidator.validateInvoiceAttachment(file))
                .isInstanceOf(BaseException.class)
                .hasMessage(INVALID_FILE_MESSAGE);
    }

    private static void assertAttachmentAccepted(String filename, String contentType, byte[] content) {
        MockMultipartFile file = multipart(filename, contentType, content);
        assertThatCode(() -> FileSignatureValidator.validateInvoiceAttachment(file))
                .doesNotThrowAnyException();
    }

    private static MockMultipartFile multipart(String filename, String contentType, byte[] content) {
        return new MockMultipartFile("file", filename, contentType, content);
    }

    private static byte[] concat(byte[] first, byte[] second) {
        byte[] merged = new byte[first.length + second.length];
        System.arraycopy(first, 0, merged, 0, first.length);
        System.arraycopy(second, 0, merged, first.length, second.length);
        return merged;
    }
}
