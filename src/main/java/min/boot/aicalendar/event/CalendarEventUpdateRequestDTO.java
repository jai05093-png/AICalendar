// 파일 역할 — 달력 일정 수정 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 title, description, category, starts_at, ends_at 선언부터 읽는다.
package min.boot.aicalendar.event;
// 일정 편집 폼이 보내는 제목·시간·공개 범위 등 입력값을 받는다.

import java.time.OffsetDateTime;

public record CalendarEventUpdateRequestDTO(
        String title, String description, String category,
        OffsetDateTime starts_at, OffsetDateTime ends_at, String visibility) {
}
