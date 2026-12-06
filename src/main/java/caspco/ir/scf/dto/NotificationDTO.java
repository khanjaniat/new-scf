package caspco.ir.scf.dto;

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
public class NotificationDTO {
    private BigDecimal notificationId;
    private BigDecimal type;
    private String message;
    private String title;
    private BigDecimal isSend;
    private LocalDateTime expireTime;
    private BigDecimal isEnable;
}
