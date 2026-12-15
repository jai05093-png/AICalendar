// 파일 역할 — 회원 등록 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 email, password, display_name 선언부터 읽는다.
package min.boot.aicalendar.user;
// 회원가입 폼에서 받는 이메일·비밀번호·표시 이름을 묶는다.

// password는 등록 요청에서만 받고, 서비스에서 PASSWORD_HASH로 변환한다.
public record AppUserCreateRequestDTO(String email, String password, String display_name) {
}
