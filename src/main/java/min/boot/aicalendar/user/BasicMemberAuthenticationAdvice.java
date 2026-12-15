// 파일 역할 — HTTP Basic 인증 예외를 HTTP 응답으로 바꾼다. 서비스의 실패를 호출한 쪽에 전하는 과정이다.
package min.boot.aicalendar.user;
// Basic 인증 오류를 401로 바꾸고 WWW-Authenticate 헤더로 인증 방식을 알린다.

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class BasicMemberAuthenticationAdvice {

    @ExceptionHandler(BasicMemberAuthenticationException.class)
    ResponseEntity<Void> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"AI Calendar\", charset=\"UTF-8\"")
                .build();
    }
}
