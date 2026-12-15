// 파일 역할 — 달력 일정 수정 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 event_id, owner_id, title, description, category 선언부터 읽는다.
package min.boot.aicalendar.event;
// 기존 수정 API가 바뀐 일정 값과 수정 시각을 반환할 때 사용한다.

import java.time.OffsetDateTime;

public record CalendarEventUpdateResponseDTO(
        Long event_id, Long owner_id, String title, String description, String category,
        OffsetDateTime starts_at, OffsetDateTime ends_at, String visibility,
        OffsetDateTime created_at, OffsetDateTime updated_at) {
}
