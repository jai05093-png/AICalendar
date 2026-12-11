package min.boot.aicalendar.event;
// 기존 일정 등록 API에 필요한 소유자 인증값과 일정 입력값을 받는다.

import java.time.OffsetDateTime;

public record CalendarEventCreateRequestDTO(
        Long owner_id, String current_password, String title, String description, String category,
        OffsetDateTime starts_at, OffsetDateTime ends_at, String visibility) {
}
