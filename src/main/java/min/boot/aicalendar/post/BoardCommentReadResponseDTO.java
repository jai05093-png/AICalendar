package min.boot.aicalendar.post;
// 댓글 본문과 작성 정보, 화면에서 수정·삭제할 수 있는지 여부를 전달한다.

import java.time.OffsetDateTime;

public record BoardCommentReadResponseDTO(Long comment_id, Long post_id, Long author_id, String display_name,
        String body, OffsetDateTime created_at, OffsetDateTime updated_at, boolean can_edit) {
}
