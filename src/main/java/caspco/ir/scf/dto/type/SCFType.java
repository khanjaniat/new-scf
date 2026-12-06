package caspco.ir.scf.dto.type;

public enum SCFType {

    BARAT(0),
    GAM(1);

    private final int id;

    SCFType(int id) {
        this.id = id;
    }

    public int getValue() {
        return id;
    }
}
