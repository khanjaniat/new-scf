package caspco.ir.scf.dto;

import java.math.BigDecimal;
import java.util.Arrays;

public enum CompanyType {
    REAL(1),
    LEGAL(2);

    private final int dbValue;

    CompanyType(int dbValue) {
        this.dbValue = dbValue;
    }

    public int getDbValue() {
        return dbValue;
    }

    public static CompanyType fromDbValue(BigDecimal dbValue) {
        if (dbValue == null) {
            return null;
        }
        return fromDbValue(dbValue.intValue());
    }

    public static CompanyType fromDbValue(int dbValue) {
        return Arrays.stream(values())
                .filter(type -> type.dbValue == dbValue)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid CompanyType value: " + dbValue));
    }
}
