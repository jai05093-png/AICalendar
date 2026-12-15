// 파일 역할 — 수면 시작과 종료 시각을 묶어 전달한다. 계산을 맡는 코드에 수면 구간의 두 값을 함께 넘길 때 쓰인다.
package min.boot.aicalendar.sleep;

import java.time.OffsetDateTime;

// Python 계산에 필요한 시간만 보낸다.
public record SleepPeriod(OffsetDateTime slept_at, OffsetDateTime woke_at) {
}
