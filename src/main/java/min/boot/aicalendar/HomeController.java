package min.boot.aicalendar;
// 기존 웹 화면을 제공하고 로그인하지 않은 회원의 보호된 화면 접근을 로그인 페이지로 돌린다.

import java.net.URI;
import jakarta.servlet.http.HttpServletRequest;
import min.boot.aicalendar.user.CalendarSession;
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

    @GetMapping("/")
    String home(HttpServletRequest request) {
        return CalendarSession.userId(request) == null ? "forward:/login.html" : "redirect:/calendar";
    }

    @GetMapping("/signup")
    String signup() {
        return "forward:/signup.html";
    }

    @GetMapping("/calendar")
    ResponseEntity<Resource> calendar(HttpServletRequest request) {
        return calendarPage(request, "templates/calendar.html");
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
