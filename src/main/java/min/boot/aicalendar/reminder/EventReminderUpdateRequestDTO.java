package min.boot.aicalendar.reminder;
// 대기 중인 예약의 새 알림 간격을 받는다.

import java.math.BigDecimal;

public record EventReminderUpdateRequestDTO(BigDecimal minutes_before) {
}
