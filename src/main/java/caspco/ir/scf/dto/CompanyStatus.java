package caspco.ir.scf.dto;

import java.util.Arrays;

public enum CompanyStatus {
    ACTIVE(1),
    INACTIVE(0);

    private final int dbValue;

    CompanyStatus(int dbValue) {
        this.dbValue = dbValue;
    }

    public int getDbValue() {
        return dbValue;
    }

    public static CompanyStatus fromDbValue(int dbValue) {
        return Arrays.stream(values())
                .filter(type -> type.dbValue == dbValue)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid CompanyStatus value: " + dbValue));
    }
}
