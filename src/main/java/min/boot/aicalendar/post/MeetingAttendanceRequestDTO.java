package min.boot.aicalendar.post;

// 모임 참석 또는 불참을 받는다. 회원 번호는 세션에서 확인한다.
public record MeetingAttendanceRequestDTO(String attendance) {
}
