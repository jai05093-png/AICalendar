package min.boot.aicalendar.friendship;
// 기존 API에서 친구 관계의 두 회원 ID와 요청·응답 상태를 반환한다.

import java.time.OffsetDateTime;

public record FriendshipReadResponseDTO(
        Long friendship_id, Long requester_id, Long addressee_id, String status,
        OffsetDateTime requested_at, OffsetDateTime responded_at) {
}
