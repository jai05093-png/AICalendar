// 파일 역할 — 모임 글를 Oracle에서 조회하고 저장하는 통로다. JPA가 기본 처리를 제공하고, 별도 조회 조건은 여기서 찾을 수 있다.
package min.boot.aicalendar.post;
// 게시글 공개 범위를 목록과 상세에 공통 적용한다. 목록은 본문을 제외한 데이터만 읽는다.

import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BoardPostRepository extends JpaRepository<BoardPost, Long> {

    // 수락된 친구 관계는 요청 방향에 관계없이 양쪽 회원에게 적용한다.
    String VISIBLE_TO_MEMBER = """
            (p.visibility = 'PUBLIC' or p.author_id = :user_id or exists (
                select 1 from Friendship f where f.status = 'ACCEPTED'
                and ((f.requester_id = p.author_id and f.addressee_id = :user_id)
                    or (f.addressee_id = p.author_id and f.requester_id = :user_id))
            ))
            """;

    // 목록에서는 작성자 이름과 제목만 조회해 CLOB 본문을 읽지 않는다.
    @Query("""
            select new min.boot.aicalendar.post.BoardPostListItemDTO(
                p.post_id, u.display_name, p.title, p.created_at, p.visibility,
                p.meeting_start, p.meeting_end, p.meeting_place
            )
            from BoardPost p, AppUser u
            where p.author_id = u.user_id and (:visibility is null or p.visibility = :visibility) and
            """ + VISIBLE_TO_MEMBER + """
            order by p.created_at desc, p.post_id desc
            """)
    Slice<BoardPostListItemDTO> findPostList(@Param("user_id") Long user_id,
            @Param("visibility") String visibility, Pageable pageable);

    @Query("select p from BoardPost p where p.post_id = :post_id and " + VISIBLE_TO_MEMBER)
    Optional<BoardPost> findVisiblePost(@Param("post_id") Long post_id, @Param("user_id") Long user_id);
}
