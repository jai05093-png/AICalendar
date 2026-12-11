package min.boot.aicalendar.event;
// 등록된 일정과 Oracle에서 채운 ID·등록 시각을 응답으로 전달한다.

import java.time.OffsetDateTime;

public record CalendarEventCreateResponseDTO(
        Long event_id, Long owner_id, String title, String description, String category,
        OffsetDateTime starts_at, OffsetDateTime ends_at, String visibility,
        OffsetDateTime created_at, OffsetDateTime updated_at) {
}
