// 파일 역할 — 모임 댓글의 DB 행을 Java 객체로 표현한다. 테이블과 컬럼이 어떤 필드와 이어지는지 매핑 어노테이션을 확인한다.
package min.boot.aicalendar.post;
// BOARD_COMMENT를 매핑한다. post_id와 author_id로 원글과 댓글 작성자를 가리킨다.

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
@Table(name = "BOARD_COMMENT")
@Getter
public class BoardComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "COMMENT_ID")
    private Long comment_id;

    @Column(name = "POST_ID", nullable = false, updatable = false)
    private Long post_id;

    @Column(name = "AUTHOR_ID", nullable = false, updatable = false)
    private Long author_id;

    @Lob
    @Column(name = "BODY", nullable = false)
    private String body;

    @Generated
    @Column(name = "CREATED_AT", insertable = false, updatable = false)
    private OffsetDateTime created_at;

    @Generated
    @Column(name = "UPDATED_AT", insertable = false)
    private OffsetDateTime updated_at;

    protected BoardComment() {
    }

    BoardComment(Long post_id, Long author_id, String body) {
        this.post_id = post_id;
        this.author_id = author_id;
        this.body = body;
    }

    void edit(String body) {
        this.body = body;
        this.updated_at = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
