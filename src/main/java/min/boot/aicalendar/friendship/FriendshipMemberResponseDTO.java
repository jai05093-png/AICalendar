// 파일 역할 — 친구 관계 친구 회원 정보 조회 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 friendship_id, user_id, display_name, status, incoming 선언부터 읽는다.
package min.boot.aicalendar.friendship;
// 웹 친구 목록에서 상대 이름, 관계 상태, 내가 받은 요청인지 여부를 표현한다.

public record FriendshipMemberResponseDTO(
        Long friendship_id, Long user_id, String display_name, String status, boolean incoming) {
}
