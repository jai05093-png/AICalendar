// 파일 역할 — 모임 글 목록 조회 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 posts, has_next 선언부터 읽는다.
package min.boot.aicalendar.post;
// 현재 페이지의 게시글과 다음 페이지 존재 여부를 화면에 전달한다.

import java.util.List;

public record BoardPostListResponseDTO(List<BoardPostListItemDTO> posts, boolean has_next) {
}
