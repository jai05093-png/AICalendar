// 파일 역할 — 친구 관계를 Oracle에서 조회하고 저장하는 통로다. JPA가 기본 처리를 제공하고, 별도 조회 조건은 여기서 찾을 수 있다.
package min.boot.aicalendar.friendship;
// 보낸 관계와 받은 관계를 조회하고, 응답·삭제가 동시에 실행될 수 있는 행을 잠근다.

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FriendshipRepository extends JpaRepository<Friendship, Long> {

    @Query("""
            select count(f) from Friendship f where f.status = 'ACCEPTED'
              and ((f.requester_id = :viewer and f.addressee_id = :owner)
                or (f.requester_id = :owner and f.addressee_id = :viewer))
            """)
    long countAcceptedBetween(@Param("viewer") Long viewer, @Param("owner") Long owner);

    @Query("""
            select f from Friendship f
            where f.requester_id = :user_id or f.addressee_id = :user_id
            order by f.requested_at desc, f.friendship_id desc
            """)
    List<Friendship> findAllForMember(@Param("user_id") Long user_id);

    @Query("""
            select new min.boot.aicalendar.friendship.FriendshipMemberResponseDTO(
                f.friendship_id, u.user_id, u.display_name, f.status,
                case when f.addressee_id = :user_id then true else false end
            )
            from Friendship f, AppUser u
            where (f.requester_id = :user_id and u.user_id = f.addressee_id)
               or (f.addressee_id = :user_id and u.user_id = f.requester_id)
            order by f.requested_at desc, f.friendship_id desc
            """)
    List<FriendshipMemberResponseDTO> findRelationshipsWithNames(@Param("user_id") Long user_id);

    // 같은 요청에 대한 수락과 거절을 동시에 처리하지 않도록 행을 잠근다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select f from Friendship f
            where f.friendship_id = :friendship_id and f.addressee_id = :user_id
            """)
    Optional<Friendship> findRequestForResponse(
            @Param("friendship_id") Long friendship_id, @Param("user_id") Long user_id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select f from Friendship f
            where f.friendship_id = :friendship_id
              and (f.requester_id = :user_id or f.addressee_id = :user_id)
            """)
    Optional<Friendship> findRequestForDeletion(
            @Param("friendship_id") Long friendship_id, @Param("user_id") Long user_id);
}
