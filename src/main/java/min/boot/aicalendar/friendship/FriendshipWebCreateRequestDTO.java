// 파일 역할 — 친구 관계 웹 화면 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 addressee_id 선언부터 읽는다.
package min.boot.aicalendar.friendship;
// 웹 친구 추가에서는 상대 회원 ID만 받는다. 요청자는 세션에서 식별한다.

public record FriendshipWebCreateRequestDTO(Long addressee_id) {
}
