package min.boot.aicalendar.reminder;
// 새 알림의 예약 ID, 시각과 초기 상태를 반환한다.

import java.time.OffsetDateTime;

public record EventReminderCreateResponseDTO(
        Long reminder_id, Long event_id, Integer minutes_before, OffsetDateTime due_at,
        String status, OffsetDateTime available_at, OffsetDateTime read_at) {
}
