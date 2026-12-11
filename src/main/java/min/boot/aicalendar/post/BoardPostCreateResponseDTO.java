package min.boot.aicalendar.post;
// 기존 작성 API에서 새로 저장한 게시글과 생성 시각을 응답으로 전달한다.

import java.time.OffsetDateTime;

public record BoardPostCreateResponseDTO(
        Long post_id, Long author_id, String title, String body,
        OffsetDateTime created_at, OffsetDateTime updated_at, String visibility) {
}
