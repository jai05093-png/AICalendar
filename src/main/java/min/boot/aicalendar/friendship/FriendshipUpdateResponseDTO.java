package min.boot.aicalendar.friendship;
// 친구 요청 처리 결과와 응답 시각을 반환한다.

import java.time.OffsetDateTime;

public record FriendshipUpdateResponseDTO(
        Long friendship_id, Long requester_id, Long addressee_id, String status,
        OffsetDateTime requested_at, OffsetDateTime responded_at) {
}
