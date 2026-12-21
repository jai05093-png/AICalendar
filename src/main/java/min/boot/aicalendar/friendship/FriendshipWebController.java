// 파일 역할 — 친구 화면의 요청을 받는다. 친구 관계가 바뀌는 규칙은 FriendshipService에서 확인한다.
package min.boot.aicalendar.friendship;
// 로그인 세션을 사용해 친구 검색·목록·요청·응답·취소를 제공한다.

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import min.boot.aicalendar.user.AppUserReadResponseDTO;
import min.boot.aicalendar.user.AppUserService;
import min.boot.aicalendar.user.CalendarSession;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/calendar/friends")
public class FriendshipWebController {

    private final FriendshipService friendshipService;
    private final AppUserService appUserService;

    public FriendshipWebController(FriendshipService friendshipService, AppUserService appUserService) {
        this.friendshipService = friendshipService;
        this.appUserService = appUserService;
    }

    @GetMapping
    public ResponseEntity<List<FriendshipMemberResponseDTO>> read(HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(friendshipService.readForMember(CalendarSession.requireUserId(request)));
    }

    @GetMapping("/members")
    public ResponseEntity<List<AppUserReadResponseDTO>> search(@RequestParam("name") String name,
            HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(appUserService.searchMembers(CalendarSession.requireUserId(request), name));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@RequestBody FriendshipWebCreateRequestDTO input, HttpServletRequest request) {
        // 요청에는 상대 회원 ID만 받고, 요청자 ID는 로그인 세션에서 결정한다.
        friendshipService.createForMember(CalendarSession.requireWriteAccess(request), input.addressee_id());
    }

    @PatchMapping("/{friendship_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void respond(@PathVariable("friendship_id") Long friendship_id, @RequestBody FriendshipUpdateRequestDTO input,
            HttpServletRequest request) {
        friendshipService.respondForMember(friendship_id, CalendarSession.requireWriteAccess(request), input);
    }

    // 수락된 친구의 삭제는 요청 취소와 구분해, 수락·취소 사이에 상태가 바뀌어도 오작동하지 않게 한다.
    @DeleteMapping("/{friendship_id}/accepted")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFriend(@PathVariable("friendship_id") Long friendship_id, HttpServletRequest request) {
        friendshipService.removeFriendForMember(friendship_id, CalendarSession.requireWriteAccess(request));
    }

    @DeleteMapping("/{friendship_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable("friendship_id") Long friendship_id, HttpServletRequest request) {
        friendshipService.cancelForMember(friendship_id, CalendarSession.requireWriteAccess(request));
    }
}
