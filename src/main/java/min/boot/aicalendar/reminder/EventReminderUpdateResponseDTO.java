package min.boot.aicalendar.reminder;
// 알림 간격 수정 후 다시 계산된 예약 시각과 상태를 반환한다.

import java.time.OffsetDateTime;

public record EventReminderUpdateResponseDTO(
        Long reminder_id, Long event_id, Integer minutes_before, OffsetDateTime due_at,
        String status, OffsetDateTime available_at, OffsetDateTime read_at) {
}
