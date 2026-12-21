// 파일 역할 — 웹에서 보는 모임 화면과 관련 요청을 처리한다. 공개 범위와 글 처리는 BoardPostService를 함께 본다.
package min.boot.aicalendar.post;
// 게시판 화면이 호출하는 페이지 조회, 상세, 작성, 수정, 삭제 API다.

import jakarta.servlet.http.HttpServletRequest;
import min.boot.aicalendar.user.AppUserService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/board/posts")
public class BoardPostWebController {

    private final BoardPostService boardPostService;
    private final AppUserService appUserService;
    private final MeetingAttendanceService meetingAttendanceService;

    public BoardPostWebController(BoardPostService boardPostService, AppUserService appUserService,
            MeetingAttendanceService meetingAttendanceService) {
        this.boardPostService = boardPostService;
        this.appUserService = appUserService;
        this.meetingAttendanceService = meetingAttendanceService;
    }

    @GetMapping
    public ResponseEntity<BoardPostListResponseDTO> list(@RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "visibility", required = false) String visibility,
            @RequestParam(name = "closed", defaultValue = "false") boolean closed, HttpServletRequest request) {
        Long user_id = CalendarSession.requireUserId(request);
        var posts = boardPostService.list(user_id, page, visibility, closed);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new BoardPostListResponseDTO(meetingAttendanceService.addCounts(posts.getContent()), posts.hasNext()));
    }

    @GetMapping("/{post_id}")
    public ResponseEntity<BoardPostWebResponseDTO> read(@PathVariable("post_id") Long post_id,
            HttpServletRequest request) {
        Long user_id = CalendarSession.requireUserId(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(response(boardPostService.readForMember(post_id, user_id), user_id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BoardPostWebResponseDTO create(@RequestBody BoardPostCreateRequestDTO input, HttpServletRequest request) {
        Long user_id = CalendarSession.requireWriteAccess(request);
        BoardPostService.requireMeetingDetails(input.meeting_start(), input.meeting_end(), input.meeting_place());
        return response(boardPostService.createForMember(user_id, input), user_id);
    }

    @PutMapping("/{post_id}")
    public BoardPostWebResponseDTO update(@PathVariable("post_id") Long post_id,
            @RequestBody BoardPostUpdateRequestDTO input, HttpServletRequest request) {
        Long user_id = CalendarSession.requireWriteAccess(request);
        BoardPostService.requireMeetingDetails(input.meeting_start(), input.meeting_end(), input.meeting_place());
        return response(boardPostService.updateForMember(post_id, user_id, input), user_id);
    }

    @DeleteMapping("/{post_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("post_id") Long post_id, HttpServletRequest request) {
        boardPostService.deleteForMember(post_id, CalendarSession.requireWriteAccess(request));
    }

    @GetMapping("/{post_id}/attendance")
    public ResponseEntity<MeetingAttendanceResponseDTO> attendance(@PathVariable("post_id") Long post_id,
            HttpServletRequest request) {
        var result = meetingAttendanceService.read(post_id, CalendarSession.requireUserId(request));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
    }

    @PutMapping("/{post_id}/attendance")
    public MeetingAttendanceResponseDTO respond(@PathVariable("post_id") Long post_id,
            @RequestBody MeetingAttendanceRequestDTO input, HttpServletRequest request) {
        return meetingAttendanceService.respond(post_id, CalendarSession.requireWriteAccess(request),
                input.attendance());
    }

    private BoardPostWebResponseDTO response(BoardPost post, Long user_id) {
        String name = appUserService.read(post.getAuthor_id()).getDisplay_name();
        return new BoardPostWebResponseDTO(post.getPost_id(), name, post.getTitle(), post.getBody(),
                post.getCreated_at(), post.getUpdated_at(), user_id.equals(post.getAuthor_id()), post.getVisibility(),
                post.getMeeting_start(), post.getMeeting_end(), post.getMeeting_place());
    }
}
