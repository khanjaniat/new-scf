package caspco.ir.scf.dto.gam.symbol.type;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

import java.util.Objects;

public enum SymbolType {
    LIMIT_INQ(-1,false,"سقف ضمانت بانک مرکزی"),
    CSD(1,true,"بورس"),
    CBI(2,true,"پول یا بانک مرکزی"),
    FCSD(4,false,"فرا بورس");

    private final Integer value;
    @Getter
    private final String faTitle;
    @Getter
    private final boolean visible;

    SymbolType(Integer value, boolean visible, String faTitle) {
        this.value = value;
        this.visible = visible;
        this.faTitle = faTitle;
    }

    @JsonCreator
    public static SymbolType fromValue(Integer value) {
        for (SymbolType symbolType : SymbolType.values()) {
            if (Objects.equals(symbolType.value, value)) {
                return symbolType;
            }
        }
        throw new IllegalArgumentException("ورودی اشتباه است");
    }

    public static String getTitle(Integer value) {
        for (SymbolType symbolType : SymbolType.values()) {
            if (symbolType.getValue().equals(value)) {
                return symbolType.getFaTitle();
            }
        }
        return null;
    }

    @JsonValue
    public Integer getValue() {
        return value;
    }
}
