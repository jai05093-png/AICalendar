package min.boot.aicalendar.friendship;
// 웹 친구 목록에서 상대 이름, 관계 상태, 내가 받은 요청인지 여부를 표현한다.

public record FriendshipMemberResponseDTO(
        Long friendship_id, Long user_id, String display_name, String status, boolean incoming) {
}
