// 파일 역할 — 모임 댓글 조회 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 comment_id, post_id, author_id, display_name, body 선언부터 읽는다.
package min.boot.aicalendar.post;
// 댓글 본문과 작성 정보, 화면에서 수정·삭제할 수 있는지 여부를 전달한다.

import java.time.OffsetDateTime;

public record BoardCommentReadResponseDTO(Long comment_id, Long post_id, Long author_id, String display_name,
        String body, OffsetDateTime created_at, OffsetDateTime updated_at, boolean can_edit) {
}
