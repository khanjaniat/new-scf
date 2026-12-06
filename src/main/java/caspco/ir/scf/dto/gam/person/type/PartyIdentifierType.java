package caspco.ir.scf.dto.gam.person.type;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

import java.util.Objects;

public enum PartyIdentifierType {
    National_Code(0,"فرد حقیقی"),
    National_Id(1,"فرد حقوقی"),
    BankIdentifierNotation(2,"بانک ها"),
    CentralBankIdentifier(3,"بانک مرکزی"),
    BranchIdentifierNotation(4,"شعبه"),
    Exchange_Organization(5,"بورس کالا"),
    Tax_Organizational_Person(6,"مالیاتی"),
    Legal_Institutes(7,"مؤسسه حقوقی");

    private final Integer value;
    @Getter
    private final String faTitle;

    PartyIdentifierType(Integer value, String faTitle) {
        this.value = value;
        this.faTitle = faTitle;
    }

    @JsonCreator
    public static PartyIdentifierType fromValue(Integer value) {
        for (PartyIdentifierType identifierType : PartyIdentifierType.values()) {
            if (Objects.equals(identifierType.value, value)) {
                return identifierType;
            }
        }
        throw new IllegalArgumentException("ورودی 0 ، 1 یا 7 است");
    }

    @JsonValue
    public Integer getValue() {
        return value;
    }
}
