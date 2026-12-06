package caspco.ir.scf.dto.gam.symbol.type;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Objects;

public enum SymbolStatus {

    PENDING(0, "در حال ایجاد یا بروز رسانی"),
    ACTIVE(1, "فعال"),
    FAILED(2, "خطا"),
    DELETING(3, "در حال حذف"),
    DELETED(4, "حذف شده");


    private final Integer value;
    private final String faTitle;

    SymbolStatus(Integer value, String title) {
        this.value = value;
        this.faTitle = title;
    }

    @JsonCreator
    public static SymbolStatus fromValue(Integer value) {
        for (SymbolStatus symbolType : SymbolStatus.values()) {
            if (Objects.equals(symbolType.value, value)) {
                return symbolType;
            }
        }
        throw new IllegalArgumentException("ورودی اشتباه است");
    }

    public static String getTitle(Integer value) {
        for (SymbolStatus symbolStatus : SymbolStatus.values()) {
            if (symbolStatus.getValue().equals(value)) {
                return symbolStatus.getFaTitle();
            }
        }
        return null;
    }

    @JsonValue
    public Integer getValue() {
        return value;
    }

    @JsonValue
    public String getFaTitle() {
        return faTitle;
    }
}
