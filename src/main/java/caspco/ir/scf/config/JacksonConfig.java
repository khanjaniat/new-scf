package caspco.ir.scf.config;

import caspco.ir.scf.util.PersianDate;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.io.IOException;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Configuration
public class JacksonConfig {


    public static class LocalDateTimeToPersianSerializer extends JsonSerializer<LocalDateTime> {
        @Override
        public void serialize(LocalDateTime value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
            } else {
                gen.writeString(PersianDate.gregorianToPersian(value));
            }
        }
    }

    public static class LocalDateToPersianSerializer extends JsonSerializer<LocalDate> {
        @Override
        public void serialize(LocalDate value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
            } else {
                gen.writeString(PersianDate.gregorianToPersian(value));
            }
        }
    }


    public static class OracleTimestampSerializer extends JsonSerializer<Timestamp> {
        @Override
        public void serialize(Timestamp value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
            } else {
                gen.writeString(PersianDate.gregorianToPersian(value.toLocalDateTime()));
            }
        }
    }


    public static class OracleDateSerializer extends JsonSerializer<Date> {
        @Override
        public void serialize(Date value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
            } else {
                LocalDateTime ldt = value.toLocalDate().atStartOfDay();
                gen.writeString(PersianDate.gregorianToPersian(ldt));
            }
        }
    }


    public static class OracleTimestampDeserializer extends JsonDeserializer<Timestamp> {
        @Override
        public Timestamp deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            String value = p.getText();
            if (value == null || value.isBlank()) {
                return null;
            }
            try {
                return Timestamp.valueOf(value.replace("T", " ").substring(0, Math.min(value.length(), 19)));
            } catch (Exception e) {
                throw new IllegalArgumentException("Invalid timestamp format: " + value, e);
            }
        }
    }


    public static class OracleDateDeserializer extends JsonDeserializer<Date> {
        @Override
        public Date deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            String value = p.getText();
            if (value == null || value.isBlank()) {
                return null;
            }
            try {
                String datePart = value.substring(0, Math.min(10, value.length()));
                return Date.valueOf(datePart);
            } catch (Exception e) {
                throw new IllegalArgumentException("Invalid date format: " + value + ", expected yyyy-MM-dd", e);
            }
        }
    }

    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        JavaTimeModule javaTimeModule = new JavaTimeModule();
        javaTimeModule.addSerializer(LocalDateTime.class, new LocalDateTimeToPersianSerializer());
        javaTimeModule.addSerializer(LocalDate.class, new LocalDateToPersianSerializer());
        mapper.registerModule(javaTimeModule);

        SimpleModule oracleDateModule = new SimpleModule("OracleDateModule");
        oracleDateModule.addSerializer(Timestamp.class, new OracleTimestampSerializer());
        oracleDateModule.addSerializer(Date.class, new OracleDateSerializer());
        oracleDateModule.addDeserializer(Timestamp.class, new OracleTimestampDeserializer());
        oracleDateModule.addDeserializer(Date.class, new OracleDateDeserializer());
        mapper.registerModule(oracleDateModule);

        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }
}
