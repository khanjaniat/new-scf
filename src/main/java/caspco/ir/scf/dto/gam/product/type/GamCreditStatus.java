package caspco.ir.scf.dto.gam.product.type;

import lombok.Getter;

@Getter
public enum GamCreditStatus {

    INACTIVE(0),ACTIVE(1);

    private final int value;

    GamCreditStatus(int value) {
        this.value = value;
    }
}
