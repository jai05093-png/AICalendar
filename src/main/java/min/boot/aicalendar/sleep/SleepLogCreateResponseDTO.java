package min.boot.aicalendar.sleep;

import java.time.OffsetDateTime;

public record SleepLogCreateResponseDTO(Long sleep_log_id, OffsetDateTime slept_at, OffsetDateTime woke_at) {
}
