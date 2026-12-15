// 파일 역할 — 친구 관계 수정 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 status 선언부터 읽는다.
package min.boot.aicalendar.friendship;
// 받은 친구 요청을 수락할지 거절할지 상태값으로 받는다.

public record FriendshipUpdateRequestDTO(String status) {
}
