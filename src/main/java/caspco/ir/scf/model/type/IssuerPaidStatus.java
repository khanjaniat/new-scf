package caspco.ir.scf.model.type;

import lombok.Getter;

import java.util.Objects;

@Getter
public enum IssuerPaidStatus {

    NON_COMPLIANCE(0,"عدم ایفای تعهد"),COMPLIANCE(1,"ایفای تعهد");

    private final Integer value;
    private final String title;

    IssuerPaidStatus(Integer value, String title) {
        this.value = value;
        this.title = title;
    }

    public static IssuerPaidStatus fromValue(Integer value) {
        if(value == null) {
            return null;
        }

        for(IssuerPaidStatus status:values()) {
            if (Objects.equals(status.value, value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("unknown");
    }

    public static String getTitle(Integer value) {
        for (IssuerPaidStatus status : IssuerPaidStatus.values()) {
            if (status.getValue().equals(value)) {
                return status.getTitle();
            }
        }
        return null;
    }
}
