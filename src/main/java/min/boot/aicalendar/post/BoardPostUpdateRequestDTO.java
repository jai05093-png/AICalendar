// 파일 역할 — 모임 글 수정 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 title, body, visibility, meeting_start, meeting_end 선언부터 읽는다.
package min.boot.aicalendar.post;
// 게시글 편집에 필요한 제목·본문·공개 범위를 받는다.

import java.time.OffsetDateTime;

public record BoardPostUpdateRequestDTO(String title, String body, String visibility,
        OffsetDateTime meeting_start, OffsetDateTime meeting_end, String meeting_place) {
    public BoardPostUpdateRequestDTO(String title, String body, String visibility) {
        this(title, body, visibility, null, null, null);
    }
}
