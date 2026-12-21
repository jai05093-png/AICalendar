// 파일 역할 — 친구 관계에 적용할 업무 규칙을 담는다. Controller가 넘긴 요청을 검토하고 저장·조회가 필요하면 Repository를 호출한다.
package min.boot.aicalendar.friendship;
// 친구 요청을 저장하고 수신자만 응답하도록 검사한다. 요청 취소 시 현재 상태를 다시 확인한다.

import java.util.List;
import java.util.Locale;

import min.boot.aicalendar.user.AppUserService;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// 친구 관계의 상태를 관리한다. 친구 요청을 보낸 상태와 수락한 상태를 구분해서 읽자.
@Service
public class FriendshipService {

    private final FriendshipRepository friendshipRepository;
    private final AppUserService appUserService;

    public FriendshipService(FriendshipRepository friendshipRepository, AppUserService appUserService) {
        this.friendshipRepository = friendshipRepository;
        this.appUserService = appUserService;
    }

    @Transactional
    public Friendship create(FriendshipCreateRequestDTO request) {
        Long requester_id = request.requester_id();
        Long addressee_id = request.addressee_id();
        if (requester_id == null || requester_id <= 0 || addressee_id == null || addressee_id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "요청자와 대상 회원 ID를 확인해 주세요.");
        }
        if (requester_id.equals(addressee_id)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "자기 자신에게 친구 요청을 보낼 수 없습니다.");
        }

        appUserService.checkCurrentPassword(requester_id, request.current_password());
        return saveRequest(requester_id, addressee_id);
    }

    @Transactional
    public Friendship createForMember(Long requester_id, Long addressee_id) {
        if (addressee_id == null || addressee_id <= 0 || requester_id.equals(addressee_id)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "대상 회원 ID를 확인해 주세요.");
        }
        return saveRequest(requester_id, addressee_id);
    }

    private Friendship saveRequest(Long requester_id, Long addressee_id) {
        appUserService.read(addressee_id);

        try {
            // Oracle은 두 회원 ID를 정렬한 값으로 중복을 확인하므로 역방향 요청도 막는다.
            return friendshipRepository.saveAndFlush(new Friendship(requester_id, addressee_id));
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation) {
                if (violation.getErrorCode() == 2291) {
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다.", exception);
                }
                String indexName = violation.getConstraintName();
                if (violation.getErrorCode() == 1 && indexName != null) {
                    String name = indexName.replace("\"", "").toUpperCase(Locale.ROOT);
                    if (name.equals("UQ_FRIENDSHIP_PAIR") || name.endsWith(".UQ_FRIENDSHIP_PAIR")) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 등록된 친구 관계입니다.", exception);
                    }
                }
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<Friendship> read(Long user_id, String current_password) {
        appUserService.checkBasicPassword(user_id, current_password);
        return friendshipRepository.findAllForMember(user_id);
    }

    @Transactional(readOnly = true)
    public List<FriendshipMemberResponseDTO> readForMember(Long user_id) {
        return friendshipRepository.findRelationshipsWithNames(user_id);
    }

    @Transactional
    public Friendship update(Long friendship_id, Long user_id, String current_password,
            FriendshipUpdateRequestDTO request) {
        appUserService.checkBasicPassword(user_id, current_password);
        return respondForMember(friendship_id, user_id, request);
    }

    @Transactional
    public Friendship respondForMember(Long friendship_id, Long user_id, FriendshipUpdateRequestDTO request) {
        String status = request.status();
        if (!"ACCEPTED".equals(status) && !"REJECTED".equals(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "상태는 ACCEPTED 또는 REJECTED여야 합니다.");
        }

        // 수신자에게만 응답을 허용하고, 행을 잠가 동시 수락과 거절이 서로 덮어쓰지 않게 한다.
        Friendship friendship = friendshipRepository.findRequestForResponse(friendship_id, user_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "받은 친구 요청을 찾을 수 없습니다."));
        if (!"PENDING".equals(friendship.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 처리된 친구 요청입니다.");
        }
        friendship.respond(status);
        return friendship;
    }

    @Transactional
    public void cancelForMember(Long friendship_id, Long user_id) {
        Friendship friendship = friendshipRepository.findRequestForDeletion(friendship_id, user_id)
                .filter(request -> user_id.equals(request.getRequester_id()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "보낸 친구 요청을 찾을 수 없습니다."));
        // 조회와 취소 사이에 수락된 관계는 유지한다.
        if (!"PENDING".equals(friendship.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 처리된 친구 요청입니다.");
        }
        friendshipRepository.delete(friendship);
    }

    @Transactional
    public void removeFriendForMember(Long friendship_id, Long user_id) {
        // 친구 관계의 두 회원 중 한 명만 삭제할 수 있다. 잠금을 잡고 현재 수락 상태를 확인한다.
        Friendship friendship = friendshipRepository.findRequestForDeletion(friendship_id, user_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "친구 관계를 찾을 수 없습니다."));
        if (!"ACCEPTED".equals(friendship.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "수락된 친구 관계만 삭제할 수 있습니다.");
        }
        friendshipRepository.delete(friendship);
    }

    @Transactional
    public void delete(Long friendship_id, Long user_id, String current_password) {
        appUserService.checkBasicPassword(user_id, current_password);
        Friendship friendship = friendshipRepository.findRequestForDeletion(friendship_id, user_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "친구 관계를 찾을 수 없습니다."));

        // 수락·거절과 경합하더라도 행에 잠금을 잡은 뒤 현재 상태로 삭제 권한을 판단한다.
        if ("PENDING".equals(friendship.getStatus()) && !user_id.equals(friendship.getRequester_id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "대기 중인 요청은 보낸 회원만 취소할 수 있습니다.");
        }

        friendshipRepository.delete(friendship);
    }
}
