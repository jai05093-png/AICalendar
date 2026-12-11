package min.boot.aicalendar.user;
// 회원가입 폼에서 받는 이메일·비밀번호·표시 이름을 묶는다.

// password는 등록 요청에서만 받고, 서비스에서 PASSWORD_HASH로 변환한다.
public record AppUserCreateRequestDTO(String email, String password, String display_name) {
}
