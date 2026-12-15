// 파일 역할 — 예약 알림의 DB 행을 Java 객체로 표현한다. 테이블과 컬럼이 어떤 필드와 이어지는지 매핑 어노테이션을 확인한다.
package min.boot.aicalendar.reminder;
// EVENT_REMINDER를 매핑한다. 일정 ID, 예약 간격, 예약 시각, 표시·읽음 상태를 보관한다.

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "EVENT_REMINDER")
@Getter
public class EventReminder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "REMINDER_ID")
    private Long reminder_id;

    @Column(name = "EVENT_ID", nullable = false, updatable = false)
    private Long event_id;

    @Column(name = "MINUTES_BEFORE", nullable = false, precision = 9, scale = 0)
    private Integer minutes_before;

    @Column(name = "DUE_AT", nullable = false)
    private OffsetDateTime due_at;

    @Column(name = "STATUS", nullable = false, length = 10)
    private String status;

    @Column(name = "AVAILABLE_AT")
    private OffsetDateTime available_at;

    @Column(name = "READ_AT")
    private OffsetDateTime read_at;

    protected EventReminder() {
    }

    EventReminder(Long event_id, Integer minutes_before, OffsetDateTime due_at) {
        this.event_id = event_id;
        this.minutes_before = minutes_before;
        this.due_at = due_at;
        this.status = "PENDING";
    }

    public void moveWithEvent(OffsetDateTime starts_at) {
        due_at = starts_at.minusMinutes(minutes_before);
    }

    void changeSchedule(Integer minutes_before, OffsetDateTime due_at) {
        this.minutes_before = minutes_before;
        this.due_at = due_at;
    }
}
