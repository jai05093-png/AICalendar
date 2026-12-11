package min.boot.aicalendar.post;

// 내 응답과 실제 참석 인원을 함께 반환한다.
public record MeetingAttendanceResponseDTO(String attendance, long attending_count) {
}
