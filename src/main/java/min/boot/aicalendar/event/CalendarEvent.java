// 파일 역할 — 달력 일정의 DB 행을 Java 객체로 표현한다. 테이블과 컬럼이 어떤 필드와 이어지는지 매핑 어노테이션을 확인한다.
package min.boot.aicalendar.event;
// CALENDAR_EVENT를 매핑한다. 시작·종료 시각에는 오프셋이 있고, owner_id는 일정 소유자의 ID다.

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "CALENDAR_EVENT")
@Getter
public class CalendarEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "EVENT_ID")
    private Long event_id;

    @Column(name = "OWNER_ID", nullable = false)
    private Long owner_id;

    @Column(name = "TITLE", nullable = false, length = 200)
    private String title;

    @Column(name = "DESCRIPTION", length = 1000)
    private String description;

    @Column(name = "CATEGORY", length = 50)
    private String category;

    @Column(name = "STARTS_AT", nullable = false)
    private OffsetDateTime starts_at;

    @Column(name = "ENDS_AT", nullable = false)
    private OffsetDateTime ends_at;

    @Column(name = "VISIBILITY", nullable = false, length = 10)
    private String visibility;

    // Oracle의 기본값으로 채워진 시각을 INSERT 직후 읽는다.
    @Generated
    @Column(name = "CREATED_AT", insertable = false, updatable = false)
    private OffsetDateTime created_at;

    @Generated
    @Column(name = "UPDATED_AT", insertable = false)
    private OffsetDateTime updated_at;

    protected CalendarEvent() {
    }

    CalendarEvent(Long owner_id, String title, String description, String category,
            OffsetDateTime starts_at, OffsetDateTime ends_at, String visibility) {
        this.owner_id = owner_id;
        this.title = title;
        this.description = description;
        this.category = category;
        this.starts_at = starts_at;
        this.ends_at = ends_at;
        this.visibility = visibility;
    }

    void updateDetails(String title, String description, String category,
            OffsetDateTime starts_at, OffsetDateTime ends_at, String visibility) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.starts_at = starts_at;
        this.ends_at = ends_at;
        this.visibility = visibility;
        this.updated_at = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
