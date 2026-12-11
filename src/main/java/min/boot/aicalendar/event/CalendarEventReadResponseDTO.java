package min.boot.aicalendar.event;
// 달력이 표시하는 일정 데이터와 공개 범위·저장 시각을 담는다.

import java.time.OffsetDateTime;

public record CalendarEventReadResponseDTO(
        Long event_id, Long owner_id, String title, String description, String category,
        OffsetDateTime starts_at, OffsetDateTime ends_at, String visibility,
        OffsetDateTime created_at, OffsetDateTime updated_at) {
}
