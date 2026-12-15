// 파일 역할 — HTTP Basic 회원 인증에 실패한 상황을 구분하는 예외다.
package min.boot.aicalendar.user;
// Basic 인증이 실패했음을 공통 HTTP 응답 처리기로 전달한다.

public class BasicMemberAuthenticationException extends RuntimeException {
}
