// 파일 역할 — 모임 참석 여부 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 attendance, attending_count 선언부터 읽는다.
package min.boot.aicalendar.post;

import java.util.List;

// 내 응답과 참석·불참 인원 및 회원 이름을 반환한다.
public record MeetingAttendanceResponseDTO(String attendance, long attending_count, long declined_count,
                                           List<String> attending_names, List<String> declined_names) {
}
