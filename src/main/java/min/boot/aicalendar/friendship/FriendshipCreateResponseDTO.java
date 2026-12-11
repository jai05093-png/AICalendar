package min.boot.aicalendar.friendship;
// 새 친구 요청의 ID와 방향, 상태, 요청 시각을 반환한다.

import java.time.OffsetDateTime;

public record FriendshipCreateResponseDTO(
        Long friendship_id, Long requester_id, Long addressee_id, String status, OffsetDateTime requested_at) {
}
