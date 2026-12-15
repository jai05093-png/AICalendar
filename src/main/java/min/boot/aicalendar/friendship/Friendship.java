// 파일 역할 — 친구 관계의 DB 행을 Java 객체로 표현한다. 테이블과 컬럼이 어떤 필드와 이어지는지 매핑 어노테이션을 확인한다.
package min.boot.aicalendar.friendship;
// FRIENDSHIP 한 행을 매핑한다. 요청자와 수신자를 보관하고 응답 시 상태와 시각을 기록한다.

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
@Table(name = "FRIENDSHIP")
@Getter
public class Friendship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "FRIENDSHIP_ID")
    private Long friendship_id;

    @Column(name = "REQUESTER_ID", nullable = false)
    private Long requester_id;

    @Column(name = "ADDRESSEE_ID", nullable = false)
    private Long addressee_id;

    @Column(name = "STATUS", nullable = false, length = 10)
    private String status;

    // Oracle 기본값으로 생성된 요청 시각을 INSERT 직후 읽는다.
    @Generated
    @Column(name = "REQUESTED_AT", insertable = false, updatable = false)
    private OffsetDateTime requested_at;

    @Column(name = "RESPONDED_AT")
    private OffsetDateTime responded_at;

    protected Friendship() {
    }

    Friendship(Long requester_id, Long addressee_id) {
        this.requester_id = requester_id;
        this.addressee_id = addressee_id;
        this.status = "PENDING";
    }

    void respond(String status) {
        this.status = status;
        this.responded_at = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
