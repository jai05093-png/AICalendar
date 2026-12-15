// 파일 역할 — 알림 목록의 한 항목 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 reminder_id, event_id, title, due_at 선언부터 읽는다.
package min.boot.aicalendar.reminder;

import java.time.OffsetDateTime;

// 로그인한 회원의 미확인 알림에 필요한 일정 정보다.
public record ReminderInboxItemDTO(Long reminder_id, Long event_id, String title, OffsetDateTime due_at) {
}
