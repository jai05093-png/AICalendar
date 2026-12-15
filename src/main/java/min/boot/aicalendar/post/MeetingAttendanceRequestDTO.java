// 파일 역할 — 모임 참석 여부 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 attendance 선언부터 읽는다.
package min.boot.aicalendar.post;

// 모임 참석 또는 불참을 받는다. 회원 번호는 세션에서 확인한다.
public record MeetingAttendanceRequestDTO(String attendance) {
}
