package caspco.ir.scf.dto;

import java.util.Arrays;

public enum CreditType {
    BRAT(1),
    GAM(2),
    REFACTOR(3),
    BRATTRANSAFER(4),
    BRATDISCOUNT(5);

    private final int dbValue;

    CreditType(int dbValue) {
        this.dbValue = dbValue;
    }

    public int getDbValue() {
        return dbValue;
    }

    public static CreditType fromDbValue(int dbValue) {
        return Arrays.stream(values())
                .filter(type -> type.dbValue == dbValue)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid CreditType value: " + dbValue));
    }
}
