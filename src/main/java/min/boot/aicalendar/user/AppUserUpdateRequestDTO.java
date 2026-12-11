package min.boot.aicalendar.user;
// 표시 이름을 변경할 때 새 이름과 현재 비밀번호를 받는다.

public record AppUserUpdateRequestDTO(String display_name, String current_password) {
}
