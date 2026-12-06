package caspco.ir.scf.model;

import caspco.ir.scf.dto.CompanyType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.math.BigDecimal;

@Converter(autoApply = true)
public class CompanyTypeConverter implements AttributeConverter<CompanyType, BigDecimal> {

    @Override
    public BigDecimal convertToDatabaseColumn(CompanyType companyType) {
        if (companyType == null) {
            return null;
        }
        return BigDecimal.valueOf(companyType.getDbValue());
    }

    @Override
    public CompanyType convertToEntityAttribute(BigDecimal dbData) {
        if (dbData == null) {
            return null;
        }
        return CompanyType.fromDbValue(dbData.intValue());
    }
}

