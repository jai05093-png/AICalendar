package min.boot.aicalendar.post;
// 게시판 목록 한 줄의 데이터다. 본문은 상세 조회 때 가져온다.

import java.time.OffsetDateTime;

public record BoardPostListItemDTO(Long post_id, String display_name, String title, OffsetDateTime created_at,
        String visibility, OffsetDateTime meeting_start,
        OffsetDateTime meeting_end, String meeting_place, long attending_count) {
    public BoardPostListItemDTO(Long post_id, String display_name, String title, OffsetDateTime created_at,
            String visibility, OffsetDateTime meeting_start, OffsetDateTime meeting_end, String meeting_place) {
        this(post_id, display_name, title, created_at, visibility, meeting_start, meeting_end, meeting_place, 0);
    }

    BoardPostListItemDTO withAttendingCount(long count) {
        return new BoardPostListItemDTO(post_id, display_name, title, created_at, visibility,
                meeting_start, meeting_end, meeting_place, count);
    }
}
