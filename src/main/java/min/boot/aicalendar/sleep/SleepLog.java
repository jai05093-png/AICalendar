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
