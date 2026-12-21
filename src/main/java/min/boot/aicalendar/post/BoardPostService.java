// 파일 역할 — 모임 글에 적용할 업무 규칙을 담는다. Controller가 넘긴 요청을 검토하고 저장·조회가 필요하면 Repository를 호출한다.
package min.boot.aicalendar.post;
// 게시글의 입력값과 공개 범위를 관리하고 작성자에게만 수정과 삭제를 허용한다.

import java.time.OffsetDateTime;

import min.boot.aicalendar.user.AppUserService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// 화면에서 모임이라고 부르는 글을 관리한다. 글의 공개 범위는 조회 권한을 판단할 때 쓰인다.
@Service
public class BoardPostService {

    private static final int PAGE_SIZE = 20;

    private final BoardPostRepository boardPostRepository;
    private final AppUserService appUserService;

    public BoardPostService(BoardPostRepository boardPostRepository, AppUserService appUserService) {
        this.boardPostRepository = boardPostRepository;
        this.appUserService = appUserService;
    }

    @Transactional
    public BoardPost create(Long author_id, String current_password, BoardPostCreateRequestDTO request) {
        appUserService.checkBasicPassword(author_id, current_password);
        return createForMember(author_id, request);
    }

    @Transactional
    public BoardPost createForMember(Long author_id, BoardPostCreateRequestDTO request) {
        // 본문은 줄바꿈과 공백을 유지한 채 저장한다.
        BoardPost post = new BoardPost(author_id, validateTitle(request.title()), validateBody(request.body()),
                validateVisibility(request.visibility() == null ? "PUBLIC" : request.visibility()));
        setMeetingDetails(post, request.meeting_start(), request.meeting_end(), request.meeting_place());
        return boardPostRepository.saveAndFlush(post);
    }

    @Transactional(readOnly = true)
    public BoardPost read(Long post_id, Long user_id, String current_password) {
        appUserService.checkBasicPassword(user_id, current_password);
        return readForMember(post_id, user_id);
    }

    @Transactional(readOnly = true)
    public BoardPost readForMember(Long post_id, Long user_id) {
        // 상세 주소로 직접 접근해도 목록과 같은 공개 범위 조건을 적용한다.
        return boardPostRepository.findVisiblePost(post_id, user_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다."));
    }

    @Transactional
    public void delete(Long post_id, Long user_id, String current_password) {
        appUserService.checkBasicPassword(user_id, current_password);
        deleteForMember(post_id, user_id);
    }

    @Transactional(readOnly = true)
    public Slice<BoardPostListItemDTO> list(Long user_id, int page) {
        return list(user_id, page, null);
    }

    @Transactional(readOnly = true)
    public Slice<BoardPostListItemDTO> list(Long user_id, int page, String visibility) {
        return list(user_id, page, visibility, false);
    }

    @Transactional(readOnly = true)
    public Slice<BoardPostListItemDTO> list(Long user_id, int page, String visibility, boolean closed) {
        if (page < 0 || page > Integer.MAX_VALUE / PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지 번호를 확인해 주세요.");
        }
        return boardPostRepository.findPostList(user_id, visibility == null ? null : validateVisibility(visibility),
                closed, OffsetDateTime.now(), PageRequest.of(page, PAGE_SIZE));
    }

    @Transactional
    public BoardPost updateForMember(Long post_id, Long user_id, BoardPostUpdateRequestDTO request) {
        BoardPost post = findOwnedPost(post_id, user_id);
        String visibility = request.visibility() == null ? post.getVisibility() : request.visibility();
        post.edit(validateTitle(request.title()), validateBody(request.body()), validateVisibility(visibility));
        setMeetingDetails(post, request.meeting_start(), request.meeting_end(), request.meeting_place());
        return post;
    }

    static void requireMeetingDetails(OffsetDateTime start, OffsetDateTime end, String place) {
        if (start == null || end == null || !end.isAfter(start) || place == null || place.isBlank()
                || place.strip().codePointCount(0, place.strip().length()) > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "모임 날짜·시간·장소를 확인해 주세요.");
        }
    }

    private void setMeetingDetails(BoardPost post, OffsetDateTime start, OffsetDateTime end, String place) {
        // 기존 CRUD의 요청에는 모임 정보가 없을 수 있다.
        if (start == null && end == null && place == null) return;
        requireMeetingDetails(start, end, place);
        post.setMeetingDetails(start, end, place.strip());
    }

    @Transactional
    public void deleteForMember(Long post_id, Long user_id) {
        // 부모 글이 삭제되면 Oracle의 외래 키가 연결된 댓글을 함께 삭제한다.
        boardPostRepository.delete(findOwnedPost(post_id, user_id));
    }

    private BoardPost findOwnedPost(Long post_id, Long user_id) {
        BoardPost post = readForMember(post_id, user_id);
        // 작성자 ID를 비교해 편집·삭제 권한을 서버에서 확인한다.
        if (!user_id.equals(post.getAuthor_id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "게시글 작성자만 수정하거나 삭제할 수 있습니다.");
        }
        return post;
    }

    private String validateTitle(String value) {
        String title = value == null ? "" : value.strip();
        if (title.isEmpty() || title.codePointCount(0, title.length()) > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "제목은 1자 이상 200자 이하로 입력해 주세요.");
        }
        return title;
    }

    private String validateBody(String body) {
        if (body == null || body.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "게시글 본문을 입력해 주세요.");
        }
        return body;
    }

    private String validateVisibility(String visibility) {
        if (!"PUBLIC".equals(visibility) && !"FRIENDS".equals(visibility)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "공개 범위를 확인해 주세요.");
        }
        return visibility;
    }
}
