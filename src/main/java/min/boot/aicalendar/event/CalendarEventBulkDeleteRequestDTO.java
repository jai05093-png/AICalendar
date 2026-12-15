// 파일 역할 — 달력 일정 여러 건 삭제 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 event_ids 선언부터 읽는다.
package min.boot.aicalendar.event;
// 일정 관리 화면에서 사용자가 선택한 일정 ID 목록을 받는다.

import java.util.List;

public record CalendarEventBulkDeleteRequestDTO(List<Long> event_ids) {
}
