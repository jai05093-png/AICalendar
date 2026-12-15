// 파일 역할 — 친구 공개 일정 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 title, starts_at, ends_at 선언부터 읽는다.
package min.boot.aicalendar.event;

import java.time.OffsetDateTime;

public record FriendCalendarEventDTO(String title, OffsetDateTime starts_at, OffsetDateTime ends_at) {
}
