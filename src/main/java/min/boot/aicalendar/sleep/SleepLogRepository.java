// 파일 역할 — 수면 기록를 Oracle에서 조회하고 저장하는 통로다. JPA가 기본 처리를 제공하고, 별도 조회 조건은 여기서 찾을 수 있다.
package min.boot.aicalendar.sleep;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SleepLogRepository extends JpaRepository<SleepLog, Long> {
    @Query("""
            select count(s) from SleepLog s where s.user_id = :user_id
                and (:excluded_id is null or s.sleep_log_id <> :excluded_id)
                and s.slept_at < :woke_at and s.woke_at > :slept_at
            """)
    long countOverlapping(@Param("user_id") Long user_id, @Param("excluded_id") Long excluded_id,
            @Param("slept_at") OffsetDateTime slept_at, @Param("woke_at") OffsetDateTime woke_at);

    @Query("select count(s) from SleepLog s where s.sleep_log_id = :id and s.user_id = :user_id")
    long countOwned(@Param("id") Long id, @Param("user_id") Long user_id);

    @Query("""
            select new min.boot.aicalendar.sleep.SleepLogRecordDTO(s.sleep_log_id, s.slept_at, s.woke_at)
            from SleepLog s where s.user_id = :user_id
                and s.woke_at >= :start and s.woke_at < :end
            order by s.woke_at desc, s.sleep_log_id desc
            """)
    List<SleepLogRecordDTO> findRecent(@Param("user_id") Long user_id,
            @Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end);

    // 소유자 조건을 변경문에도 넣어 다른 회원의 기록을 수정하거나 삭제할 수 없게 한다.
    @Modifying
    @Query("""
            update SleepLog s set s.slept_at = :slept_at, s.woke_at = :woke_at
            where s.sleep_log_id = :id and s.user_id = :user_id
            """)
    int updateOwned(@Param("id") Long id, @Param("user_id") Long user_id,
            @Param("slept_at") OffsetDateTime slept_at, @Param("woke_at") OffsetDateTime woke_at);

    @Modifying
    @Query("delete from SleepLog s where s.sleep_log_id = :id and s.user_id = :user_id")
    int deleteOwned(@Param("id") Long id, @Param("user_id") Long user_id);
}
