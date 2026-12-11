package min.boot.aicalendar.reminder;
// 일정 시작 몇 분 전에 알림을 예약할지 입력받는다.

import java.math.BigDecimal;

public record EventReminderCreateRequestDTO(BigDecimal minutes_before) {
}
