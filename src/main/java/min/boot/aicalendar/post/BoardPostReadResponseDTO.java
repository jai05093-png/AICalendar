// 파일 역할 — 모임 글 조회 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 post_id, author_id, title, body, created_at 선언부터 읽는다.
package min.boot.aicalendar.post;
// 기존 상세 API에서 공개 범위 검사를 통과한 게시글의 본문과 작성 정보를 반환한다.

import java.time.OffsetDateTime;

public record BoardPostReadResponseDTO(
        Long post_id, Long author_id, String title, String body,
        OffsetDateTime created_at, OffsetDateTime updated_at, String visibility) {
}
