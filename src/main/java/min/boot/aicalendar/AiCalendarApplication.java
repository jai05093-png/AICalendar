package min.boot.aicalendar;
// IntelliJ나 Gradle에서 실행하는 Spring Boot 진입점이다. 이 패키지 아래 컴포넌트를 등록한다.

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class AiCalendarApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiCalendarApplication.class, args);
    }

}
