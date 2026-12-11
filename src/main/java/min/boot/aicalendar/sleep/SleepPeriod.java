package min.boot.aicalendar.sleep;

import java.time.OffsetDateTime;

// Python 계산에 필요한 시간만 보낸다.
public record SleepPeriod(OffsetDateTime slept_at, OffsetDateTime woke_at) {
}
