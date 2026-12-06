package caspco.ir.scf.dto.type;

import lombok.Getter;

import java.util.Objects;


@Getter
public enum IssuanceDeadlineAccepted {

    REJECTED(0, "عدم پذیرش اقرار نامه"),
    ACCEPTED(1, "پذیرش اقرار نامه");


    private final Integer value;
    private final String title;

    IssuanceDeadlineAccepted(Integer value, String title) {
        this.value = value;
        this.title = title;
    }

    public static IssuanceDeadlineAccepted fromValue(Integer value) {
        for (IssuanceDeadlineAccepted deadlineAccepted : IssuanceDeadlineAccepted.values()) {
            if (Objects.equals(deadlineAccepted.value, value)) {
                return deadlineAccepted;
            }
        }
        throw new IllegalArgumentException("ورودی اشتباه است");
    }
}
