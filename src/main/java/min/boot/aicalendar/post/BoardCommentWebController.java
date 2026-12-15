// 파일 역할 — 모임 상세 화면의 댓글 요청을 받는다. 댓글을 실제로 처리하는 부분은 BoardCommentService다.
package min.boot.aicalendar.post;
// 특정 게시글 아래의 댓글 API다. 로그인 세션으로 사용자를 식별한다.

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import min.boot.aicalendar.user.CalendarSession;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/board/posts/{post_id}/comments")
public class BoardCommentWebController {

    private final BoardCommentService boardCommentService;

    public BoardCommentWebController(BoardCommentService boardCommentService) {
        this.boardCommentService = boardCommentService;
    }

    @GetMapping
    public ResponseEntity<List<BoardCommentReadResponseDTO>> read(@PathVariable("post_id") Long post_id,
            HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(boardCommentService.read(post_id, CalendarSession.requireUserId(request)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@PathVariable("post_id") Long post_id, @RequestBody BoardCommentWriteRequestDTO input,
            HttpServletRequest request) {
        boardCommentService.create(post_id, CalendarSession.requireWriteAccess(request), input);
    }

    @PutMapping("/{comment_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable("post_id") Long post_id, @PathVariable("comment_id") Long comment_id,
            @RequestBody BoardCommentWriteRequestDTO input, HttpServletRequest request) {
        boardCommentService.update(post_id, comment_id, CalendarSession.requireWriteAccess(request), input);
    }

    @DeleteMapping("/{comment_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("post_id") Long post_id, @PathVariable("comment_id") Long comment_id,
            HttpServletRequest request) {
        boardCommentService.delete(post_id, comment_id, CalendarSession.requireWriteAccess(request));
    }
}
