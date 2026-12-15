// 파일 역할 — Spring Boot가 Python API를 부르는 곳이다. 요청 주소와 JSON으로 보낼 자료를 짝지어 읽으면 두 프로젝트가 어떻게 연결되는지 알 수 있다.
package min.boot.aicalendar.sleep;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

import min.boot.aicalendar.event.CalendarEventService.DateRangeSchedule;
import min.boot.aicalendar.event.CalendarEventService.DaySchedule;
import min.boot.aicalendar.event.CalendarEventService.MonthSchedule;
import min.boot.aicalendar.event.CalendarEventService.UpcomingSchedule;
import min.boot.aicalendar.event.CalendarEventService.WeekSchedule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class SleepSummaryClient {
    private final RestClient client;
    private final RestClient chatClient;

    public SleepSummaryClient(@Value("${AICALENDAR_PYTHON_BASE_URL:http://127.0.0.1:8000}") String baseUrl) {
        var http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2)).build();
        this.client = createClient(http, baseUrl, Duration.ofSeconds(4));
        this.chatClient = createClient(http, baseUrl, Duration.ofSeconds(42));
    }


    private RestClient createClient(HttpClient http, String baseUrl, Duration timeout) {
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(timeout);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    // Spring Boot에서 회원의 기록을 고른 뒤 Python에 시각 목록을 보내 평균 계산을 맡긴다.
    public SleepSummaryResponseDTO summarize(List<SleepPeriod> periods) {
        return request(client, "/internal/sleep-summary", periods, SleepSummaryResponseDTO.class);
    }

    public SleepChatResponseDTO chat(String question, List<SleepPeriod> periods) {
        return request(chatClient, "/internal/sleep-chat",
                new SleepChatInput(question, periods), SleepChatResponseDTO.class);
    }

    public SleepChatResponseDTO compareWeeks(SleepLogService.WeeklySleepInput input) {
        return request(chatClient, "/internal/sleep-week-comparison", input, SleepChatResponseDTO.class);
    }

    // 조회가 끝난 일정 목록을 Python에 전달해 챗봇에서 읽을 문장으로 바꾼다.
    public SleepChatResponseDTO upcomingSchedule(UpcomingSchedule schedule) {
        return request(client, "/internal/upcoming-schedule", schedule, SleepChatResponseDTO.class);
    }

    public SleepChatResponseDTO dateRangeSchedule(DateRangeSchedule schedule) {
        return request(client, "/internal/date-range-schedule", schedule, SleepChatResponseDTO.class);
    }

    public SleepChatResponseDTO monthSchedule(MonthSchedule schedule) {
        return request(client, "/internal/month-schedule", schedule, SleepChatResponseDTO.class);
    }

    public SleepChatResponseDTO weekSchedule(WeekSchedule schedule) {
        return request(client, "/internal/week-schedule", schedule, SleepChatResponseDTO.class);
    }

    public SleepChatResponseDTO daySchedule(DaySchedule schedule) {
        return request(client, "/internal/day-schedule", schedule, SleepChatResponseDTO.class);
    }

    private <T> T request(RestClient target, String path, Object payload, Class<T> type) {
        try {
            var result = target.post().uri(path)
                    .contentType(MediaType.APPLICATION_JSON).body(payload)
                    .retrieve().body(type);
            if (result == null) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Python 응답을 받지 못했습니다.");
            }
            return result;
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Python 서비스에 연결하지 못했습니다.", exception);
        }
    }

    private record SleepChatInput(String question, List<SleepPeriod> periods) {
    }
}
