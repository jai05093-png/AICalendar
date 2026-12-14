package min.boot.aicalendar.event;

import java.time.OffsetDateTime;

public record FriendCalendarEventDTO(String title, OffsetDateTime starts_at, OffsetDateTime ends_at) {
}
