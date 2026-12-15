// 파일 역할 — 친구 관계 수정 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 friendship_id, requester_id, addressee_id, status, requested_at 선언부터 읽는다.
package min.boot.aicalendar.friendship;
// 친구 요청 처리 결과와 응답 시각을 반환한다.

import java.time.OffsetDateTime;

public record FriendshipUpdateResponseDTO(
        Long friendship_id, Long requester_id, Long addressee_id, String status,
        OffsetDateTime requested_at, OffsetDateTime responded_at) {
}
