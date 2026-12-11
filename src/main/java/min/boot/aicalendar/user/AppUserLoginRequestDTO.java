package min.boot.aicalendar.user;
// 이메일과 비밀번호를 받아 HTTP 세션을 시작하기 위한 요청이다.

public record AppUserLoginRequestDTO(String email, String password) {
}
