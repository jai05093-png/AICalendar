package min.boot.aicalendar.reminder;
// 알림 예약 목록에서 간격, 예약 시각, 상태, 표시·읽음 시각을 전달한다.

import java.time.OffsetDateTime;

public record EventReminderReadResponseDTO(
        Long reminder_id, Long event_id, Integer minutes_before, OffsetDateTime due_at,
        String status, OffsetDateTime available_at, OffsetDateTime read_at) {
}
