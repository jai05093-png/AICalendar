// 파일 역할 — 친구 관계 API 요청을 받아 입력을 읽고 Service를 호출한다. 주소와 HTTP 요청 방식은 매핑 어노테이션에서 확인한다.
package min.boot.aicalendar.friendship;
// 기존 친구 CRUD API를 제공한다. 요청별 회원 확인 방식은 서비스에서 적용한다.

import java.util.List;

import min.boot.aicalendar.user.BasicMemberCredentials;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FriendshipController {

    private final FriendshipService friendshipService;

    public FriendshipController(FriendshipService friendshipService) {
        this.friendshipService = friendshipService;
    }

    @PostMapping("/api/friendships")
    @ResponseStatus(HttpStatus.CREATED)
    public FriendshipCreateResponseDTO create(@RequestBody FriendshipCreateRequestDTO request) {
        Friendship friendship = friendshipService.create(request);
        return new FriendshipCreateResponseDTO(friendship.getFriendship_id(), friendship.getRequester_id(),
                friendship.getAddressee_id(), friendship.getStatus(), friendship.getRequested_at());
    }

    @GetMapping("/api/friendships")
    public ResponseEntity<List<FriendshipReadResponseDTO>> read(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        List<FriendshipReadResponseDTO> friendships =
                friendshipService.read(credentials.getUser_id(), credentials.getCurrent_password()).stream()
                        .map(friendship -> new FriendshipReadResponseDTO(
                                friendship.getFriendship_id(), friendship.getRequester_id(),
                                friendship.getAddressee_id(), friendship.getStatus(),
                                friendship.getRequested_at(), friendship.getResponded_at()))
                        .toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(friendships);
    }

    @PatchMapping("/api/friendships/{friendship_id}")
    public ResponseEntity<FriendshipUpdateResponseDTO> update(
            @PathVariable("friendship_id") Long friendship_id,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody FriendshipUpdateRequestDTO request) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        Friendship friendship = friendshipService.update(
                friendship_id, credentials.getUser_id(), credentials.getCurrent_password(), request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new FriendshipUpdateResponseDTO(friendship.getFriendship_id(), friendship.getRequester_id(),
                        friendship.getAddressee_id(), friendship.getStatus(), friendship.getRequested_at(),
                        friendship.getResponded_at()));
    }

    @DeleteMapping("/api/friendships/{friendship_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("friendship_id") Long friendship_id,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        friendshipService.delete(friendship_id, credentials.getUser_id(), credentials.getCurrent_password());
    }
}
