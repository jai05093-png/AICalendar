package min.boot.aicalendar.post;
// 현재 페이지의 게시글과 다음 페이지 존재 여부를 화면에 전달한다.

import java.util.List;

public record BoardPostListResponseDTO(List<BoardPostListItemDTO> posts, boolean has_next) {
}
