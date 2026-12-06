package caspco.ir.scf.dto.type;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class IssuanceDeadlineAcceptedConverter implements AttributeConverter<IssuanceDeadlineAccepted, Integer> {
    @Override
    public Integer convertToDatabaseColumn(IssuanceDeadlineAccepted issuanceDeadlineAccepted) {
        return issuanceDeadlineAccepted == null ? null : issuanceDeadlineAccepted.getValue();
    }

    @Override
    public IssuanceDeadlineAccepted convertToEntityAttribute(Integer value) {
        return value == null ? null : IssuanceDeadlineAccepted.fromValue(value);
    }
}
