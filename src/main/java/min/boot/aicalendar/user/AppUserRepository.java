// 파일 역할 — 회원를 Oracle에서 조회하고 저장하는 통로다. JPA가 기본 처리를 제공하고, 별도 조회 조건은 여기서 찾을 수 있다.
package min.boot.aicalendar.user;
// 회원 엔티티를 Oracle에서 읽고 저장한다. 회원 검색은 표시 이름과 ID만 조회한다.

import java.util.Optional;
import java.util.List;
import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AppUser u where u.user_id = :user_id")
    Optional<AppUser> lockForSleepLogWrite(@Param("user_id") Long user_id);

    // 이메일만 비교해 user_id를 메서드 기반 쿼리의 속성 경로로 해석하는 문제를 피한다.
    @Query("select case when count(u) > 0 then true else false end from AppUser u where u.email = :email")
    boolean existsByEmail(@Param("email") String email);

    Optional<AppUser> findByEmail(String email);

    @Query("""
            select new min.boot.aicalendar.user.AppUserReadResponseDTO(u.user_id, u.display_name)
            from AppUser u
            where u.user_id <> :user_id and locate(lower(:name), lower(u.display_name)) > 0
            order by lower(u.display_name), u.user_id
            """)
    List<AppUserReadResponseDTO> findMembersByDisplayName(
            @Param("user_id") Long user_id, @Param("name") String name, Pageable limit);
}
