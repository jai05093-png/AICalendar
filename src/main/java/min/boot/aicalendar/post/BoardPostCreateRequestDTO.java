package min.boot.aicalendar.post;
// 게시글 작성 폼에서 제목·본문·공개 범위를 받는다.

import java.time.OffsetDateTime;

public record BoardPostCreateRequestDTO(String title, String body, String visibility,
        OffsetDateTime meeting_start, OffsetDateTime meeting_end, String meeting_place) {
    public BoardPostCreateRequestDTO(String title, String body, String visibility) {
        this(title, body, visibility, null, null, null);
    }
}
