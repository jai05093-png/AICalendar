package min.boot.aicalendar.event;
// 기존 수정 API가 바뀐 일정 값과 수정 시각을 반환할 때 사용한다.

import java.time.OffsetDateTime;

public record CalendarEventUpdateResponseDTO(
        Long event_id, Long owner_id, String title, String description, String category,
        OffsetDateTime starts_at, OffsetDateTime ends_at, String visibility,
        OffsetDateTime created_at, OffsetDateTime updated_at) {
}
