package min.boot.aicalendar.event;
// 일정 관리 화면에서 사용자가 선택한 일정 ID 목록을 받는다.

import java.util.List;

public record CalendarEventBulkDeleteRequestDTO(List<Long> event_ids) {
}
