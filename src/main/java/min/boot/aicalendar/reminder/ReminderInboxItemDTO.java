package min.boot.aicalendar.reminder;

import java.time.OffsetDateTime;

// 로그인한 회원의 미확인 알림에 필요한 일정 정보다.
public record ReminderInboxItemDTO(Long reminder_id, Long event_id, String title, OffsetDateTime due_at) {
}
