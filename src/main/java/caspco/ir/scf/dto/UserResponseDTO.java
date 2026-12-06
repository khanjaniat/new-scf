package caspco.ir.scf.dto;

import caspco.ir.scf.model.User;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponseDTO {
    private String name;
    private String family;
    private String companyName;
    private BigDecimal userId;
    private BigDecimal companyId;
    private BigDecimal isActive;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createDate;
    private BigDecimal roleId;
    private BigDecimal isComplete;



}
