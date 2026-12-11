package min.boot.aicalendar.user;
// 회원 삭제 전에 현재 비밀번호를 다시 확인하기 위한 요청이다.

public record AppUserDeleteRequestDTO(String current_password) {
}
