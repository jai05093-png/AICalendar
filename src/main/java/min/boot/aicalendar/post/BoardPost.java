// 파일 역할 — 모임 글의 DB 행을 Java 객체로 표현한다. 테이블과 컬럼이 어떤 필드와 이어지는지 매핑 어노테이션을 확인한다.
package min.boot.aicalendar.post;
// BOARD_POST를 매핑한다. 긴 본문은 Oracle CLOB으로 저장하고 공개 범위를 함께 보관한다.

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "BOARD_POST")
@Getter
public class BoardPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "POST_ID")
    private Long post_id;

    @Column(name = "AUTHOR_ID", nullable = false, updatable = false)
    private Long author_id;

    @Column(name = "TITLE", nullable = false, length = 200)
    private String title;

    @Lob
    @Column(name = "BODY", nullable = false)
    private String body;

    @Column(name = "VISIBILITY", nullable = false, length = 10)
    private String visibility;

    @Column(name = "MEETING_START")
    private OffsetDateTime meeting_start;

    @Column(name = "MEETING_END")
    private OffsetDateTime meeting_end;

    @Column(name = "MEETING_PLACE", length = 200)
    private String meeting_place;

    void setMeetingDetails(OffsetDateTime start, OffsetDateTime end, String place) {
        meeting_start = start;
        meeting_end = end;
        meeting_place = place;
    }

    // Oracle이 설정한 등록 시각과 초기 수정 시각을 INSERT 직후 읽는다.
    @Generated
    @Column(name = "CREATED_AT", insertable = false, updatable = false)
    private OffsetDateTime created_at;

    @Generated
    @Column(name = "UPDATED_AT", insertable = false)
    private OffsetDateTime updated_at;

    protected BoardPost() {
    }

    BoardPost(Long author_id, String title, String body, String visibility) {
        this.author_id = author_id;
        this.title = title;
        this.body = body;
        this.visibility = visibility;
    }

    void edit(String title, String body, String visibility) {
        this.title = title;
        this.body = body;
        this.visibility = visibility;
        this.updated_at = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
