// 파일 역할 — 모임 글 웹 화면 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 post_id, display_name, title, body, created_at 선언부터 읽는다.
package min.boot.aicalendar.post;
// 게시판 상세 화면의 데이터와 수정·삭제 버튼을 표시할 권한을 전달한다.

import java.time.OffsetDateTime;

public record BoardPostWebResponseDTO(Long post_id, String display_name, String title, String body,
        OffsetDateTime created_at, OffsetDateTime updated_at, boolean can_edit, String visibility, OffsetDateTime meeting_start,
        OffsetDateTime meeting_end, String meeting_place) {
}
