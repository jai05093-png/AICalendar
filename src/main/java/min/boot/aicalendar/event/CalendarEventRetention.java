// 파일 역할 — 설정에 따라 오래된 일정을 정리하는 부분이다. 어떤 시점의 일정이 정리 대상인지 살펴볼 수 있다.
package min.boot.aicalendar.event;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "aicalendar.event-retention.enabled", havingValue = "true")
public class CalendarEventRetention {
    private static final Logger LOGGER = LoggerFactory.getLogger(CalendarEventRetention.class);
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final CalendarEventRepository repository;

    public CalendarEventRetention(CalendarEventRepository repository) {
        this.repository = repository;
    }

    @Scheduled(cron = "${aicalendar.event-retention.cron:0 0 3 * * *}", zone = "Asia/Seoul")
    @Transactional
    public void deleteExpiredEvents() {
        // 일정의 종료 시각부터 한국 시간 기준 1년을 보관한다.
        OffsetDateTime cutoff = ZonedDateTime.now(SEOUL).minusYears(1).toOffsetDateTime();
        int deleted = repository.deleteEndedBefore(cutoff);
        LOGGER.info("종료 후 보관 기간이 지난 일정 {}건을 삭제했습니다.", deleted);
    }
}
