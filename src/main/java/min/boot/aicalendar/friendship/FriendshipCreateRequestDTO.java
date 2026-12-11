package min.boot.aicalendar.friendship;
// 기존 API에서 요청자·수신자 ID와 요청자의 비밀번호를 받는다.

public record FriendshipCreateRequestDTO(Long requester_id, Long addressee_id, String current_password) {
}
