// 파일 역할 — 달력 일정 여러 건 삭제 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 deleted_count 선언부터 읽는다.
package min.boot.aicalendar.event;
// 일괄 삭제가 끝난 뒤 실제 처리한 일정 건수를 반환한다.

public record CalendarEventBulkDeleteResponseDTO(int deleted_count) {
}
