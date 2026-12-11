package min.boot.aicalendar.friendship;
// 웹 친구 추가에서는 상대 회원 ID만 받는다. 요청자는 세션에서 식별한다.

public record FriendshipWebCreateRequestDTO(Long addressee_id) {
}
