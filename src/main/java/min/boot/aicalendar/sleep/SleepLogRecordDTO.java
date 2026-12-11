package min.boot.aicalendar.sleep;

import java.time.OffsetDateTime;

public record SleepLogRecordDTO(Long sleep_log_id, OffsetDateTime slept_at, OffsetDateTime woke_at) {
}
