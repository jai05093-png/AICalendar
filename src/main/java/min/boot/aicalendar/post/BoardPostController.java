// 파일 역할 — 모임 글 API 요청을 받아 입력을 읽고 Service를 호출한다. 주소와 HTTP 요청 방식은 매핑 어노테이션에서 확인한다.
package min.boot.aicalendar.post;
// 기존 게시글 API를 제공한다. 인증 후 게시판 서비스에서 공개 여부와 작성자 권한을 판단한다.

import min.boot.aicalendar.user.BasicMemberCredentials;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BoardPostController {

    private final BoardPostService boardPostService;

    public BoardPostController(BoardPostService boardPostService) {
        this.boardPostService = boardPostService;
    }

    @PostMapping("/api/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public BoardPostCreateResponseDTO create(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody BoardPostCreateRequestDTO request) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        BoardPost post = boardPostService.create(credentials.getUser_id(), credentials.getCurrent_password(), request);
        return new BoardPostCreateResponseDTO(post.getPost_id(), post.getAuthor_id(), post.getTitle(),
                post.getBody(), post.getCreated_at(), post.getUpdated_at(), post.getVisibility());
    }

    @GetMapping("/api/posts/{post_id}")
    public ResponseEntity<BoardPostReadResponseDTO> read(
            @PathVariable("post_id") Long post_id,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        BoardPost post = boardPostService.read(post_id, credentials.getUser_id(), credentials.getCurrent_password());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new BoardPostReadResponseDTO(post.getPost_id(), post.getAuthor_id(), post.getTitle(),
                        post.getBody(), post.getCreated_at(), post.getUpdated_at(), post.getVisibility()));
    }

    @DeleteMapping("/api/posts/{post_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("post_id") Long post_id,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        boardPostService.delete(post_id, credentials.getUser_id(), credentials.getCurrent_password());
    }
}
