// 파일 역할 — 웹 로그인 상태를 다루는 API의 진입점이다. 브라우저가 현재 회원을 확인하는 흐름은 React의 AuthApp.jsx와 함께 읽는다.
package min.boot.aicalendar.user;
// 브라우저 로그인·세션 확인·로그아웃 API를 제공한다.

import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// 로그인 상태를 확인하는 웹 API다. 회원 정보가 들어 있는 로그인 세션부터 따라가면 된다.
@RestController
public class AppUserSessionController {

    private final AppUserService appUserService;

    public AppUserSessionController(AppUserService appUserService) {
        this.appUserService = appUserService;
    }

    @PostMapping(value = "/api/session", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void login(@RequestBody AppUserLoginRequestDTO input, HttpServletRequest request) {
        // 비밀번호 비교에 성공해 반환된 회원 ID로만 세션을 연다.
        CalendarSession.open(request, appUserService.login(input.email(), input.password()));
    }

    @GetMapping("/api/session")
    public ResponseEntity<Map<String, String>> session(HttpServletRequest request) {
        CalendarSession.requireUserId(request);
        // 브라우저는 토큰을 후속 변경 요청에 싣고, 이 응답 자체는 캐시에 보관하지 않는다.
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("csrf_token", CalendarSession.csrfToken(request)));
    }

    @PostMapping("/api/session/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        CalendarSession.requireWriteAccess(request);
        request.getSession(false).invalidate();
    }
}
