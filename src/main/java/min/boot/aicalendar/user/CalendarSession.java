// 파일 역할 — 달력에서 사용하는 로그인 세션을 다룬다. 이후 요청이 어느 회원의 것인지 알아내는 과정에 필요하다.
package min.boot.aicalendar.user;
// 서버 세션에서 로그인한 회원을 식별하고, 변경 요청의 CSRF 토큰을 확인한다.

import java.util.Objects;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class CalendarSession {

    private static final String USER_ID = "calendar.user_id";
    private static final String CSRF_TOKEN = "calendar.csrf";

    private CalendarSession() {}

    public static void open(HttpServletRequest request, Long user_id) {
        // 로그인 전에 쓰던 세션 ID가 인증 세션으로 이어지지 않도록 새 세션을 발급한다.
        HttpSession existing = request.getSession(false);
        if (existing != null) {
            existing.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(USER_ID, user_id);
        session.setAttribute(CSRF_TOKEN, UUID.randomUUID().toString());
        session.setMaxInactiveInterval(30 * 60);
    }

    public static Long userId(HttpServletRequest request) {
        // 인증 여부를 조회할 때 getSession(false)를 사용하면 익명 요청에 세션을 새로 만들지 않는다.
        HttpSession session = request.getSession(false);
        return session == null ? null : (Long) session.getAttribute(USER_ID);
    }

    public static Long requireUserId(HttpServletRequest request) {
        Long user_id = userId(request);
        if (user_id == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return user_id;
    }

    public static String csrfToken(HttpServletRequest request) {
        return (String) request.getSession(false).getAttribute(CSRF_TOKEN);
    }

    public static Long requireWriteAccess(HttpServletRequest request) {
        Long user_id = requireUserId(request);
        // 세션 쿠키와 함께 세션에 저장된 토큰을 보내야 데이터 변경 요청을 처리할 수 있다.
        if (!Objects.equals(csrfToken(request), request.getHeader("X-Calendar-CSRF"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "요청을 다시 확인해 주세요.");
        }
        return user_id;
    }
}
