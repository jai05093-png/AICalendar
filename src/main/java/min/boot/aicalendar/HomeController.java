// 파일 역할 — 로그인과 달력 등 웹 화면 주소의 시작점이다. 어떤 주소가 어떤 화면으로 연결되는지 확인할 때 읽는다.
package min.boot.aicalendar;
// 기존 웹 화면을 제공하고 로그인하지 않은 회원의 보호된 화면 접근을 로그인 페이지로 돌린다.

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.http.HttpServletRequest;
import min.boot.aicalendar.user.CalendarSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
class HomeController {
    private static final String CALENDAR_PAGE = "templates/calendar.html";
    private final boolean retentionEnabled;

    HomeController(@Value("${aicalendar.event-retention.enabled:false}") String retentionEnabled) {
        this.retentionEnabled = "true".equalsIgnoreCase(retentionEnabled);
    }

    @GetMapping("/")
    String home(HttpServletRequest request) {
        return CalendarSession.userId(request) == null ? "forward:/login.html" : "redirect:/calendar";
    }

    @GetMapping("/signup")
    String signup() {
        return "forward:/signup.html";
    }

    @GetMapping("/calendar")
    ResponseEntity<Resource> calendar(HttpServletRequest request) throws IOException {
        var response = calendarPage(request, CALENDAR_PAGE);
        Resource page = response.getBody();
        if (page == null) {
            return response;
        }
        String notice = retentionEnabled
                ? "<p>종료 후 1년이 지나면 연결된 알림과 함께 삭제돼요</p>"
                : "";
        String html = page.getContentAsString(StandardCharsets.UTF_8)
                .replace("<!-- EVENT_RETENTION_NOTICE -->", notice);
        return ResponseEntity.ok().contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                .cacheControl(CacheControl.noStore())
                .body(new ByteArrayResource(html.getBytes(StandardCharsets.UTF_8)));
    }

    @GetMapping("/calendar/react")
    ResponseEntity<Resource> reactCalendar(HttpServletRequest request) {
        return calendarPage(request, "templates/react-calendar/index.html");
    }

    @GetMapping("/board")
    ResponseEntity<Resource> board(HttpServletRequest request) {
        return calendarPage(request, "templates/board.html");
    }

    private ResponseEntity<Resource> calendarPage(HttpServletRequest request, String path) {
        if (CalendarSession.userId(request) == null) {
            return ResponseEntity.status(302).location(URI.create("/")).cacheControl(CacheControl.noStore()).build();
        }
        Resource page = new ClassPathResource(path);
        if (!page.exists()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "React 달력을 먼저 빌드해 주세요.");
        }
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).cacheControl(CacheControl.noStore())
                .body(page);
    }
}
