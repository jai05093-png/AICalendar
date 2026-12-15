// 파일 역할 — 달력 일정 등록 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 owner_id, current_password, title, description, category 선언부터 읽는다.
package min.boot.aicalendar.event;
// 기존 일정 등록 API에 필요한 소유자 인증값과 일정 입력값을 받는다.

import java.time.OffsetDateTime;

public record CalendarEventCreateRequestDTO(
        Long owner_id, String current_password, String title, String description, String category,
        OffsetDateTime starts_at, OffsetDateTime ends_at, String visibility) {
}
