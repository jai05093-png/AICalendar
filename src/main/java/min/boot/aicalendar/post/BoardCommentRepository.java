// 파일 역할 — 모임 댓글를 Oracle에서 조회하고 저장하는 통로다. JPA가 기본 처리를 제공하고, 별도 조회 조건은 여기서 찾을 수 있다.
package min.boot.aicalendar.post;
// 게시글별 댓글을 조회하면서 작성자 이름과 현재 회원의 수정 가능 여부를 계산한다.

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BoardCommentRepository extends JpaRepository<BoardComment, Long> {

    @Query("""
            select new min.boot.aicalendar.post.BoardCommentReadResponseDTO(
                c.comment_id, c.post_id, c.author_id, u.display_name, c.body, c.created_at, c.updated_at,
                case when c.author_id = :user_id then true else false end
            )
            from BoardComment c, AppUser u
            where c.post_id = :post_id and c.author_id = u.user_id
            order by c.created_at, c.comment_id
            """)
    List<BoardCommentReadResponseDTO> findComments(@Param("post_id") Long post_id, @Param("user_id") Long user_id);
}
