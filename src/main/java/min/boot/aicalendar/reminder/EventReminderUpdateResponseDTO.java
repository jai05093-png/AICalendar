// 파일 역할 — 예약 알림 수정 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 reminder_id, event_id, minutes_before, due_at, status 선언부터 읽는다.
package min.boot.aicalendar.reminder;
// 알림 간격 수정 후 다시 계산된 예약 시각과 상태를 반환한다.

import java.time.OffsetDateTime;

public record EventReminderUpdateResponseDTO(
        Long reminder_id, Long event_id, Integer minutes_before, OffsetDateTime due_at,
        String status, OffsetDateTime available_at, OffsetDateTime read_at) {
}
