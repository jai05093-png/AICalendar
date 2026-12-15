// 파일 역할 — 친구 관계 등록 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 requester_id, addressee_id, current_password 선언부터 읽는다.
package min.boot.aicalendar.friendship;
// 기존 API에서 요청자·수신자 ID와 요청자의 비밀번호를 받는다.

public record FriendshipCreateRequestDTO(Long requester_id, Long addressee_id, String current_password) {
}
