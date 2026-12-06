package caspco.ir.scf.service;

import org.springframework.stereotype.Service;

@Service
public class VerhoeffService {

    private static final int TAX_ID_LENGTH = 22;
    private static final int MEMORY_ID_LENGTH = 6;
    private static final int DATE_HEX_LENGTH = 5;
    private static final int SERIAL_HEX_LENGTH = 10;
    private static final int DATE_DECIMAL_PAD_LENGTH = 6;
    private static final int SERIAL_DECIMAL_PAD_LENGTH = 12;

    private static final String[] D_ROWS = {
            "0123456789",
            "1234067895",
            "2340178956",
            "3401289567",
            "4012395678",
            "5987604321",
            "6598710432",
            "7659821043",
            "8765932104",
            "9876543210"
    };

    private static final String[] P_ROWS = {
            "0123456789",
            "1576283094",
            "5803796142",
            "8916043527",
            "9453126870",
            "4286573901",
            "2793806415",
            "7046913258"
    };

    private static final String INV_ROW = "0432156789";

    private static final int[][] D = buildTable(D_ROWS);
    private static final int[][] P = buildTable(P_ROWS);
    private static final int[] INV = stringToIntArray(INV_ROW);


    public String verhoeffAlg(String text) {
        return generateVerhoeff(text);
    }


    public String generateVerhoeff(String numToChk) {
        int c = 0;
        int[] digits = stringToReversedIntArray(numToChk);
        for (int i = 0; i < digits.length; i++) {
            c = D[c][P[(i + 1) % 8][digits[i]]];
        }
        return String.valueOf(INV[c]);
    }


    public boolean validateVerhoeff(String numToChk) {
        int c = 0;
        int[] digits = stringToReversedIntArray(numToChk);
        for (int i = 0; i < digits.length; i++) {
            c = D[c][P[i % 8][digits[i]]];
        }
        return c == 0;
    }

    public boolean validateTaxId(String taxId) {
        String decimalString = toVerhoeffDecimalString(taxId);
        if (decimalString == null) {
            return false;
        }
        return validateVerhoeff(decimalString);
    }

    public boolean validateCheckDigit(String numToChk) {
        return validateTaxId(numToChk);
    }

    private String toVerhoeffDecimalString(String taxId) {
        if (taxId == null) {
            return null;
        }
        String normalized = taxId.trim().toUpperCase();
        if (normalized.length() != TAX_ID_LENGTH) {
            return null;
        }
        if (!normalized.chars().allMatch(Character::isLetterOrDigit)) {
            return null;
        }
        char checkDigit = normalized.charAt(21);
        if (!Character.isDigit(checkDigit)) {
            return null;
        }

        String memoryDecimal = convertMemoryIdToDecimal(normalized.substring(0, MEMORY_ID_LENGTH));
        int dateStart = MEMORY_ID_LENGTH;
        int serialStart = dateStart + DATE_HEX_LENGTH;
        String dateDecimal = convertHexPartToDecimal(
                normalized.substring(dateStart, serialStart), DATE_DECIMAL_PAD_LENGTH);
        String serialDecimal = convertHexPartToDecimal(
                normalized.substring(serialStart, serialStart + SERIAL_HEX_LENGTH), SERIAL_DECIMAL_PAD_LENGTH);
        if (dateDecimal == null || serialDecimal == null) {
            return null;
        }
        return memoryDecimal + dateDecimal + serialDecimal + checkDigit;
    }

    private String convertMemoryIdToDecimal(String memoryId) {
        StringBuilder sb = new StringBuilder();
        for (char ch : memoryId.toCharArray()) {
            if (Character.isDigit(ch)) {
                sb.append(ch);
            } else {
                sb.append((int) ch);
            }
        }
        return sb.toString();
    }

    private String convertHexPartToDecimal(String hex, int padLength) {
        try {
            long value = Long.parseLong(hex, 16);
            return String.format("%0" + padLength + "d", value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int[][] buildTable(String[] rows) {
        int[][] table = new int[rows.length][];
        for (int i = 0; i < rows.length; i++) {
            table[i] = stringToIntArray(rows[i]);
        }
        return table;
    }


    private static int[] stringToIntArray(String numToChk) {
        int length = numToChk.length();
        int[] digits = new int[length + 1];
        for (int i = 0; i <= length; i++) {
            if (i < length) {
                digits[i] = Character.digit(numToChk.charAt(i), 10);
            }
        }
        return digits;
    }

    private static int[] stringToReversedIntArray(String numToChk) {
        int length = numToChk.length();
        int[] digits = new int[length];
        for (int i = 0; i < length; i++) {
            digits[i] = Character.digit(numToChk.charAt(length - 1 - i), 10);
        }
        return digits;
    }
}
