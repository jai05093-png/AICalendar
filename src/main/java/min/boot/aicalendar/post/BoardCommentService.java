// 파일 역할 — 모임 댓글에 적용할 업무 규칙을 담는다. Controller가 넘긴 요청을 검토하고 저장·조회가 필요하면 Repository를 호출한다.
package min.boot.aicalendar.post;
// 게시글을 읽을 수 있는 회원에게 댓글 접근을 허용하고, 변경은 댓글 작성자로 제한한다.

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BoardCommentService {

    private final BoardCommentRepository boardCommentRepository;
    private final BoardPostService boardPostService;

    public BoardCommentService(BoardCommentRepository boardCommentRepository, BoardPostService boardPostService) {
        this.boardCommentRepository = boardCommentRepository;
        this.boardPostService = boardPostService;
    }

    @Transactional(readOnly = true)
    public List<BoardCommentReadResponseDTO> read(Long post_id, Long user_id) {
        // 댓글을 조회하기 전에 게시글의 공개 범위를 확인한다. 글을 볼 수 없으면 댓글에도 접근할 수 없다.
        boardPostService.readForMember(post_id, user_id);
        return boardCommentRepository.findComments(post_id, user_id);
    }

    @Transactional
    public BoardComment create(Long post_id, Long user_id, BoardCommentWriteRequestDTO input) {
        boardPostService.readForMember(post_id, user_id);
        return boardCommentRepository.saveAndFlush(new BoardComment(post_id, user_id, requireBody(input.body())));
    }

    @Transactional
    public void update(Long post_id, Long comment_id, Long user_id, BoardCommentWriteRequestDTO input) {
        findOwnedComment(post_id, comment_id, user_id).edit(requireBody(input.body()));
    }

    @Transactional
    public void delete(Long post_id, Long comment_id, Long user_id) {
        boardCommentRepository.delete(findOwnedComment(post_id, comment_id, user_id));
    }

    private BoardComment findOwnedComment(Long post_id, Long comment_id, Long user_id) {
        // 댓글 주소를 직접 호출해도 부모 글의 공개 범위와 댓글 소속을 먼저 확인한다.
        boardPostService.readForMember(post_id, user_id);
        BoardComment comment = boardCommentRepository.findById(comment_id)
                .filter(item -> post_id.equals(item.getPost_id()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다."));
        if (!user_id.equals(comment.getAuthor_id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "댓글 작성자만 수정하거나 삭제할 수 있습니다.");
        }
        return comment;
    }

    private String requireBody(String body) {
        if (body == null || body.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "댓글 내용을 입력해 주세요.");
        }
        return body;
    }
}
