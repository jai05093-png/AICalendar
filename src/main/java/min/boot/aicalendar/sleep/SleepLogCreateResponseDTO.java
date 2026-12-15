// 파일 역할 — 수면 기록 등록 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 sleep_log_id, slept_at, woke_at 선언부터 읽는다.
package min.boot.aicalendar.sleep;

import java.time.OffsetDateTime;

public record SleepLogCreateResponseDTO(Long sleep_log_id, OffsetDateTime slept_at, OffsetDateTime woke_at) {
}
