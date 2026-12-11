package min.boot.aicalendar.event;
// 일괄 삭제가 끝난 뒤 실제 처리한 일정 건수를 반환한다.

public record CalendarEventBulkDeleteResponseDTO(int deleted_count) {
}
