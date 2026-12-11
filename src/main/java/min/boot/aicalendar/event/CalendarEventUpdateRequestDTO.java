package min.boot.aicalendar.event;
// 일정 편집 폼이 보내는 제목·시간·공개 범위 등 입력값을 받는다.

import java.time.OffsetDateTime;

public record CalendarEventUpdateRequestDTO(
        String title, String description, String category,
        OffsetDateTime starts_at, OffsetDateTime ends_at, String visibility) {
}
