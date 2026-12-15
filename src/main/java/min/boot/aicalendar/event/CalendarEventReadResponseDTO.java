// 파일 역할 — 달력 일정 조회 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 event_id, owner_id, title, description, category 선언부터 읽는다.
package min.boot.aicalendar.event;
// 달력이 표시하는 일정 데이터와 공개 범위·저장 시각을 담는다.

import java.time.OffsetDateTime;

public record CalendarEventReadResponseDTO(
        Long event_id, Long owner_id, String title, String description, String category,
        OffsetDateTime starts_at, OffsetDateTime ends_at, String visibility,
        OffsetDateTime created_at, OffsetDateTime updated_at) {
}
