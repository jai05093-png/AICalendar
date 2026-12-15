// 파일 역할 — 회원 로그인 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 email, password 선언부터 읽는다.
package min.boot.aicalendar.user;
// 이메일과 비밀번호를 받아 HTTP 세션을 시작하기 위한 요청이다.

public record AppUserLoginRequestDTO(String email, String password) {
}
