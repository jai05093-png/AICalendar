package min.boot.aicalendar.post;
// 게시판 상세 화면의 데이터와 수정·삭제 버튼을 표시할 권한을 전달한다.

import java.time.OffsetDateTime;

public record BoardPostWebResponseDTO(Long post_id, String display_name, String title, String body,
        OffsetDateTime created_at, OffsetDateTime updated_at, boolean can_edit, String visibility, OffsetDateTime meeting_start,
        OffsetDateTime meeting_end, String meeting_place) {
}
