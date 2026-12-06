package caspco.ir.scf.service;

import caspco.ir.scf.dto.FinancialRequestWithoutFilesDTO;
import caspco.ir.scf.dto.ParsedInvoiceFileDTO;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.util.FileSignatureValidator;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import static caspco.ir.scf.exception.ExceptionLog.fmt;

@Service
@Slf4j
public class InvoiceFileParserService {

    private static final Pattern SHAMSI_DATE_PATTERN = Pattern.compile("^\\d{4}/\\d{2}/\\d{2}$");
    private static final Pattern TAX_ID_PATTERN = Pattern.compile("^[A-Za-z0-9]{6}[A-Za-z0-9]{16}$");
    private static final Pattern SCIENTIFIC_AMOUNT_PATTERN = Pattern.compile("(?i).*[eE][+-]?\\d+.*");
    private static final Pattern PLAIN_INTEGER_AMOUNT_PATTERN = Pattern.compile("^\\d+$");
    private static final BigDecimal MIN_INVOICE_AMOUNT = BigDecimal.valueOf(10000);

    private final DataFormatter dataFormatter = new DataFormatter(Locale.US);

    public ParsedInvoiceFileDTO parse(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BaseException("فایل فاکتورها الزامی است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseInvoiceFile empty file"));
        }

        FileSignatureValidator.validateInvoiceSpreadsheet(file);

        try {
            return parse(file.getBytes(), file.getOriginalFilename());
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            String filename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "";
            log.error("Failed to parse invoice file {}", filename, e);
            throw new BaseException("خطا در پردازش فایل فاکتورها", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseInvoiceFile filename=%s error=%s", filename, e.getMessage()));
        }
    }

    public ParsedInvoiceFileDTO parse(byte[] content, String filename) {
        if (content == null || content.length == 0) {
            throw new BaseException("فایل فاکتورها الزامی است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseInvoiceFile empty file"));
        }

        String normalizedFilename = filename != null ? filename.toLowerCase(Locale.ROOT) : "";
        try {
            if (normalizedFilename.endsWith(".xlsx") || normalizedFilename.endsWith(".xls")) {
                return parseExcel(content);
            }
            if (normalizedFilename.endsWith(".csv") || normalizedFilename.isBlank()) {
                return parseCsv(content);
            }
            throw new BaseException("فرمت فایل پشتیبانی نمی‌شود. فقط CSV یا Excel مجاز است",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseInvoiceFile filename=%s", normalizedFilename));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to parse invoice file {}", normalizedFilename, e);
            throw new BaseException("خطا در پردازش فایل فاکتورها", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseInvoiceFile filename=%s error=%s", normalizedFilename, e.getMessage()));
        }
    }

    private ParsedInvoiceFileDTO parseCsv(byte[] content) throws Exception {
        List<FinancialRequestWithoutFilesDTO.InvoiceItem> invoices = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(content), StandardCharsets.UTF_8))) {
            String line;
            int lineNo = 0;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                line = stripBom(line.trim());
                if (line.isEmpty()) {
                    continue;
                }
                String[] columns = normalizeCsvColumns(splitCsvLine(line));
                if (isBlankDataRow(columns)) {
                    continue;
                }
                if (isHeaderRow(columns)) {
                    continue;
                }
                try {
                    invoices.add(parseRow(columns, lineNo));
                } catch (BaseException e) {
                    errors.add(e.getMessage());
                }
            }
        }

        if (!errors.isEmpty()) {
            throw new BaseException(
                    buildParseFailureMessage(errors),
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseCsv errorCount=%s parsedCount=%s", errors.size(), invoices.size()));
        }

        return buildResult(invoices);
    }

    private ParsedInvoiceFileDTO parseExcel(byte[] content) throws Exception {
        List<FinancialRequestWithoutFilesDTO.InvoiceItem> invoices = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(content))) {
            Sheet sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
            if (sheet == null) {
                throw new BaseException("فایل Excel فاقد برگه داده است", ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("parseExcel empty sheet"));
            }

            for (int rowIndex = 0; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                int lineNo = rowIndex + 1;
                if (shouldSkipExcelRow(row, lineNo, errors)) {
                    continue;
                }
                try {
                    invoices.add(parseExcelRow(row, lineNo));
                } catch (BaseException e) {
                    errors.add(e.getMessage());
                }
            }
        }

        if (!errors.isEmpty()) {
            throw new BaseException(
                    buildParseFailureMessage(errors),
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseExcel errorCount=%s parsedCount=%s", errors.size(), invoices.size()));
        }

        return buildResult(invoices);
    }

    private boolean shouldSkipExcelRow(Row row, int lineNo, List<String> errors) {
        if (row == null) {
            return true;
        }
        String[] columns = readExcelRowPreview(row);
        if (isBlankDataRow(columns)) {
            if (rowHasAnyNonEmptyCell(row)) {
                errors.add("ردیف " + lineNo + " باید ۴ ستون داشته باشد: شماره فاکتور، تاریخ، شناسه مالیاتی، مبلغ");
            }
            return true;
        }
        return isHeaderRow(columns);
    }

    private boolean rowHasAnyNonEmptyCell(Row row) {
        for (Cell cell : row) {
            if (cell != null && !dataFormatter.formatCellValue(cell).trim().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private String buildParseFailureMessage(List<String> errors) {
        int errorCount = errors.size();
        StringBuilder message = new StringBuilder("پردازش فایل ناموفق بود. ")
                .append(errorCount)
                .append(" ردیف دارای خطا است");
        int previewCount = Math.min(errorCount, 5);
        for (int i = 0; i < previewCount; i++) {
            message.append(i == 0 ? ": " : " | ").append(errors.get(i));
        }
        if (errorCount > previewCount) {
            message.append(" | ...");
        }
        return message.toString();
    }

    private ParsedInvoiceFileDTO buildResult(List<FinancialRequestWithoutFilesDTO.InvoiceItem> invoices) {
        if (invoices.isEmpty()) {
            throw new BaseException("فایل فاقد ردیف فاکتور معتبر است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseInvoiceFile no rows"));
        }

        BigDecimal invoiceTotalAmount = invoices.stream()
                .map(FinancialRequestWithoutFilesDTO.InvoiceItem::getInvoiceAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return ParsedInvoiceFileDTO.builder()
                .invoices(invoices)
                .invoiceTotalAmount(invoiceTotalAmount)
                .build();
    }

    private FinancialRequestWithoutFilesDTO.InvoiceItem parseRow(String[] columns, int lineNo) {
        if (columns.length < 4) {
            throw new BaseException(
                    "ردیف " + lineNo + " باید ۴ ستون داشته باشد: شماره فاکتور، تاریخ، شناسه مالیاتی، مبلغ",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseRow line=%s columns=%s", lineNo, columns.length));
        }

        String invoiceNo = blankToNull(columns[0]);
        String invoiceDate = normalizeShamsiDate(columns[1], lineNo);
        String taxId = normalizeTaxId(columns[2], lineNo);
        BigDecimal invoiceAmount = parseAmount(columns[3], lineNo);

        return buildInvoiceItem(invoiceNo, invoiceDate, taxId, invoiceAmount, lineNo);
    }

    private FinancialRequestWithoutFilesDTO.InvoiceItem parseExcelRow(Row row, int lineNo) {
        String invoiceNo = blankToNull(readExcelTextCell(row.getCell(0)));
        String invoiceDate = readExcelDateCell(row.getCell(1), lineNo);
        String taxId = readExcelTaxIdCell(row.getCell(2), lineNo);
        BigDecimal invoiceAmount = parseExcelAmountCell(row.getCell(3), lineNo);

        return buildInvoiceItem(invoiceNo, invoiceDate, taxId, invoiceAmount, lineNo);
    }

    private FinancialRequestWithoutFilesDTO.InvoiceItem buildInvoiceItem(
            String invoiceNo, String invoiceDate, String taxId, BigDecimal invoiceAmount, int lineNo) {
        return FinancialRequestWithoutFilesDTO.InvoiceItem.builder()
                .invoiceNo(invoiceNo)
                .invoiceDate(invoiceDate)
                .taxId(taxId)
                .invoiceAmount(invoiceAmount)
                .build();
    }

    private String readExcelTextCell(Cell cell) {
        if (cell == null) {
            return "";
        }
        return dataFormatter.formatCellValue(cell).trim();
    }

    private String readExcelDateCell(Cell cell, int lineNo) {
        if (cell == null) {
            return normalizeShamsiDate("", lineNo);
        }
        CellType cellType = resolveCellType(cell);
        if (cellType == CellType.NUMERIC) {
            throw new BaseException(
                    "ردیف " + lineNo + ": فرمت تاریخ فاکتور باید YYYY/MM/DD باشد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("readExcelDateCell line=%s numericDate", lineNo));
        }
        return normalizeShamsiDate(readExcelTextCell(cell), lineNo);
    }

    private String readExcelTaxIdCell(Cell cell, int lineNo) {
        if (cell == null) {
            return normalizeTaxId("", lineNo);
        }
        CellType cellType = resolveCellType(cell);
        if (cellType == CellType.NUMERIC) {
            throw new BaseException(
                    "ردیف " + lineNo + ": شناسه مالیاتی باید دقیقاً 22 کاراکتر باشد؛  کاراکتر یا عدد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("readExcelTaxIdCell line=%s numericTaxId", lineNo));
        }
        return normalizeTaxId(readExcelTextCell(cell), lineNo);
    }

    private CellType resolveCellType(Cell cell) {
        CellType cellType = cell.getCellType();
        if (cellType == CellType.FORMULA) {
            cellType = cell.getCachedFormulaResultType();
        }
        return cellType;
    }

    private BigDecimal parseExcelAmountCell(Cell cell, int lineNo) {
        if (cell == null) {
            return normalizeInvoiceAmount(null, lineNo);
        }

        CellType cellType = cell.getCellType();
        if (cellType == CellType.FORMULA) {
            cellType = cell.getCachedFormulaResultType();
        }

        if (cellType == CellType.NUMERIC) {
            return parseAmountFromNumericCell(cell, lineNo);
        }
        if (cellType == CellType.STRING) {
            return parseAmount(cell.getStringCellValue(), lineNo);
        }
        throw new BaseException(
                "ردیف " + lineNo + ": مبلغ فاکتور باید عدد صحیح باشد (مثال: 6852382680)",
                ErrorCode.INVALID_REQUEST.getCode(),
                fmt("parseExcelAmountCell line=%s cellType=%s", lineNo, cellType));
    }

    private BigDecimal parseAmountFromNumericCell(Cell cell, int lineNo) {
        double numericValue = cell.getNumericCellValue();
        if (Double.isNaN(numericValue) || Double.isInfinite(numericValue)) {
            throw new BaseException("مبلغ فاکتور در ردیف " + lineNo + " نامعتبر است",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseAmountFromNumericCell line=%s value=%s", lineNo, numericValue));
        }

        BigDecimal amount = BigDecimal.valueOf(numericValue);
        if (amount.stripTrailingZeros().scale() > 0) {
            throw new BaseException(
                    "ردیف " + lineNo + ": مبلغ فاکتور باید عدد صحیح باشد (بدون اعشار)",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseAmountFromNumericCell line=%s value=%s", lineNo, numericValue));
        }

        amount = amount.setScale(0, RoundingMode.UNNECESSARY);

        String formatted = dataFormatter.formatCellValue(cell);
        if (SCIENTIFIC_AMOUNT_PATTERN.matcher(formatted.replace(",", "").replace(" ", "")).matches()) {
            log.warn("Excel amount row {} displayed as scientific notation [{}] but parsed as [{}]",
                    lineNo, formatted, amount.toPlainString());
        }

        return normalizeInvoiceAmount(amount, lineNo);
    }

    private BigDecimal normalizeInvoiceAmount(BigDecimal amount, int lineNo) {
        if (amount == null) {
            throw new BaseException("ردیف " + lineNo + ": مبلغ فاکتور الزامی است",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("normalizeInvoiceAmount line=%s null", lineNo));
        }
        if (amount.compareTo(MIN_INVOICE_AMOUNT) < 0) {
            throw new BaseException("ردیف " + lineNo + ": مبلغ فاکتور نمی‌تواند کمتر از 10000 باشد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("normalizeInvoiceAmount line=%s amount=%s", lineNo, amount));
        }
        return amount;
    }

    private String[] readExcelRowPreview(Row row) {
        String[] columns = new String[4];
        for (int i = 0; i < 4; i++) {
            Cell cell = row.getCell(i);
            columns[i] = cell == null ? "" : dataFormatter.formatCellValue(cell).trim();
        }
        return columns;
    }

    private boolean isHeaderRow(String[] columns) {
        String joined = String.join(" ", columns);
        return joined.contains("فاکتور") || joined.contains("مالیاتی")
                || joined.toLowerCase(Locale.ROOT).contains("invoice");
    }

    private BigDecimal parseAmount(String raw, int lineNo) {
        String normalized = raw == null ? "" : raw.trim().replace(",", "").replace(" ", "");
        if (normalized.isEmpty()) {
            return normalizeInvoiceAmount(null, lineNo);
        }
        if (SCIENTIFIC_AMOUNT_PATTERN.matcher(normalized).matches()) {
            throw new BaseException(
                    "ردیف " + lineNo + ": مبلغ فاکتور با فرمت علمی (مانند 6.85E+09) قابل پذیرش نیست. "
                            + "لطفاً ستون مبلغ را به عدد/متن بدون نمایش علمی تنظیم کنید (مثال: 6852382680)",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseAmount line=%s raw=%s", lineNo, raw));
        }
        if (!PLAIN_INTEGER_AMOUNT_PATTERN.matcher(normalized).matches()) {
            throw new BaseException(
                    "ردیف " + lineNo + ": مبلغ فاکتور باید عدد صحیح باشد (مثال: 6852382680)",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseAmount line=%s raw=%s", lineNo, raw));
        }
        try {
            return normalizeInvoiceAmount(new BigDecimal(normalized), lineNo);
        } catch (NumberFormatException e) {
            throw new BaseException("ردیف " + lineNo + ": مبلغ فاکتور نامعتبر است",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("parseAmount line=%s raw=%s", lineNo, raw));
        }
    }

    private String normalizeTaxId(String raw, int lineNo) {
        String taxId = raw == null ? "" : raw.trim().replace(" ", "");
        if (taxId.isEmpty()) {
            throw new BaseException("شناسه مالیاتی در ردیف " + lineNo + " خالی است",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("normalizeTaxId line=%s", lineNo));
        }
        if (!TAX_ID_PATTERN.matcher(taxId).matches()) {
            throw new BaseException(
                    "ردیف " + lineNo + ": شناسه مالیاتی باید دقیقاً 22 کاراکتر باشد؛  کاراکتر یا عدد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("normalizeTaxId line=%s taxId=%s", lineNo, taxId));
        }
        return taxId;
    }

    private String normalizeShamsiDate(String raw, int lineNo) {
        if (raw == null || raw.isBlank()) {
            throw new BaseException("تاریخ فاکتور در ردیف " + lineNo + " خالی است",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("normalizeShamsiDate line=%s", lineNo));
        }
        String[] parts = raw.trim().replace('-', '/').split("/");
        if (parts.length != 3) {
            throw new BaseException("ردیف " + lineNo + ": فرمت تاریخ فاکتور باید YYYY/MM/DD باشد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("normalizeShamsiDate line=%s raw=%s", lineNo, raw));
        }
        try {
            String normalized = String.format("%s/%02d/%02d",
                    parts[0].trim(),
                    Integer.parseInt(parts[1].trim()),
                    Integer.parseInt(parts[2].trim()));
            if (!SHAMSI_DATE_PATTERN.matcher(normalized).matches()) {
                throw new IllegalArgumentException("invalid pattern");
            }
            return normalized;
        } catch (Exception e) {
            throw new BaseException("ردیف " + lineNo + ": فرمت تاریخ فاکتور باید YYYY/MM/DD باشد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("normalizeShamsiDate line=%s raw=%s", lineNo, raw));
        }
    }

    private String[] normalizeCsvColumns(String[] columns) {
        if (columns.length <= 4) {
            return columns;
        }
        // Amount may contain thousand separators: e.g. 6,852,382,680 splits into extra columns
        String[] normalized = new String[4];
        normalized[0] = columns[0];
        normalized[1] = columns[1];
        normalized[2] = columns[2];
        normalized[3] = String.join(",", Arrays.copyOfRange(columns, 3, columns.length));
        return normalized;
    }

    private boolean isBlankDataRow(String[] columns) {
        for (String column : columns) {
            if (column != null && !column.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private String[] splitCsvLine(String line) {
        return line.split("\\s*,\\s*", -1);
    }

    private static String stripBom(String value) {
        if (value != null && value.startsWith("\uFEFF")) {
            return value.substring(1);
        }
        return value;
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
