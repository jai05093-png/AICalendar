package min.boot.aicalendar.post;
// 기존 상세 API에서 공개 범위 검사를 통과한 게시글의 본문과 작성 정보를 반환한다.

import java.time.OffsetDateTime;

public record BoardPostReadResponseDTO(
        Long post_id, Long author_id, String title, String body,
        OffsetDateTime created_at, OffsetDateTime updated_at, String visibility) {
}
