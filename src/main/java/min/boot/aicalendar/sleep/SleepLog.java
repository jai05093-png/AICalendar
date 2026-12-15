// 파일 역할 — 수면 기록의 DB 행을 Java 객체로 표현한다. 테이블과 컬럼이 어떤 필드와 이어지는지 매핑 어노테이션을 확인한다.
package min.boot.aicalendar.sleep;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "SLEEP_LOG")
public class SleepLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "SLEEP_LOG_ID")
    private Long sleep_log_id;

    @Column(name = "USER_ID", nullable = false, updatable = false)
    private Long user_id;

    @Column(name = "SLEPT_AT", nullable = false)
    private OffsetDateTime slept_at;

    @Column(name = "WOKE_AT", nullable = false)
    private OffsetDateTime woke_at;

    protected SleepLog() {
    }

    SleepLog(Long user_id, OffsetDateTime slept_at, OffsetDateTime woke_at) {
        this.user_id = user_id;
        this.slept_at = slept_at;
        this.woke_at = woke_at;
    }

    Long getSleep_log_id() {
        return sleep_log_id;
    }
}
