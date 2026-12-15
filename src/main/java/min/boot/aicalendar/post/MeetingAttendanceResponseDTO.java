// 파일 역할 — 모임 참석 여부 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 attendance, attending_count 선언부터 읽는다.
package min.boot.aicalendar.post;

// 내 응답과 실제 참석 인원을 함께 반환한다.
public record MeetingAttendanceResponseDTO(String attendance, long attending_count) {
}
