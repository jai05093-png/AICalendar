// 파일 역할 — 예약 알림 등록 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 reminder_id, event_id, minutes_before, due_at, status 선언부터 읽는다.
package min.boot.aicalendar.reminder;
// 새 알림의 예약 ID, 시각과 초기 상태를 반환한다.

import java.time.OffsetDateTime;

public record EventReminderCreateResponseDTO(
        Long reminder_id, Long event_id, Integer minutes_before, OffsetDateTime due_at,
        String status, OffsetDateTime available_at, OffsetDateTime read_at) {
}
