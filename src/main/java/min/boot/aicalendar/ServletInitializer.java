package min.boot.aicalendar;
// WAR를 외부 서블릿 컨테이너에 배포할 때 Spring Boot 애플리케이션을 시작한다.

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

public class ServletInitializer extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(AiCalendarApplication.class);
    }

}
