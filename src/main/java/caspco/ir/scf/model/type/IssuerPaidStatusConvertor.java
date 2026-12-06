package caspco.ir.scf.model.type;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class IssuerPaidStatusConvertor implements AttributeConverter<IssuerPaidStatus, Integer> {
    @Override
    public Integer convertToDatabaseColumn(IssuerPaidStatus issuerPaidStatus) {
        return issuerPaidStatus == null ? null : issuerPaidStatus.getValue();
    }

    @Override
    public IssuerPaidStatus convertToEntityAttribute(Integer value) {
        return value == null ? null : IssuerPaidStatus.fromValue(value);
    }
}
