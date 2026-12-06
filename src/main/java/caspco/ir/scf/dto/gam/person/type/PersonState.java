package caspco.ir.scf.dto.gam.person.type;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

import java.util.Objects;

public enum PersonState {
    Active(0,"فعال"),
    NOActive(1,"غیر فعال");

    private final Integer value;
    @Getter
    private final String faTitle;

    PersonState(Integer value, String faTitle) {
        this.value = value;
        this.faTitle = faTitle;
    }

    @JsonCreator
    public static PersonState fromValue(Integer value) {
        for (PersonState state : PersonState.values()) {
            if (Objects.equals(state.value, value)) {
                return state;
            }
        }
        throw new IllegalArgumentException("ورودی 0 یا 1 است");
    }

    public static String getTitle(Integer value) {
        for (PersonState personState : PersonState.values()) {
            if (personState.getValue().equals(value)) {
                return personState.getFaTitle();
            }
        }
        return null;
    }

    @JsonValue
    public Integer getValue() {
        return value;
    }
}
