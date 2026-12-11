package min.boot.aicalendar.user;
// 수정이 끝난 회원의 ID와 표시 이름을 반환한다.

public record AppUserUpdateResponseDTO(Long user_id, String display_name) {
}
