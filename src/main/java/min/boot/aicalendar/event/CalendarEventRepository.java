// 파일 역할 — 달력 일정를 Oracle에서 조회하고 저장하는 통로다. JPA가 기본 처리를 제공하고, 별도 조회 조건은 여기서 찾을 수 있다.
package min.boot.aicalendar.event;
// 일정 데이터베이스 조회를 담당한다. 기간 겹침 조건과 일괄 삭제 대상 잠금도 여기서 정의한다.

import java.time.OffsetDateTime;
import java.util.List;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CalendarEventRepository extends JpaRepository<CalendarEvent, Long> {

    @Query("""
            select new min.boot.aicalendar.event.FriendCalendarEventDTO(e.title, e.starts_at, e.ends_at)
            from CalendarEvent e where e.owner_id = :owner and e.visibility = 'FRIENDS'
              and e.starts_at < :end and e.ends_at > :start
              and exists (select f.friendship_id from Friendship f where f.status = 'ACCEPTED'
                and ((f.requester_id = :viewer and f.addressee_id = :owner)
                  or (f.requester_id = :owner and f.addressee_id = :viewer)))
            order by e.starts_at, e.event_id
            """)
    List<FriendCalendarEventDTO> findSharedRange(@Param("viewer") Long viewer, @Param("owner") Long owner,
            @Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end);

    // 일정에 연결된 알림은 Oracle 외래 키의 ON DELETE CASCADE로 함께 정리된다.
    @Modifying
    @Query("delete from CalendarEvent e where e.ends_at < :cutoff")
    int deleteEndedBefore(@Param("cutoff") OffsetDateTime cutoff);

    // 조회 구간과 겹치는 일정은 구간 시작 전에 시작했어도 포함한다.
    @Query("""
            select e from CalendarEvent e where e.owner_id = :owner_id
            and e.starts_at < :range_end and e.ends_at > :range_start
            order by e.starts_at, e.event_id
            """)
    List<CalendarEvent> findInRange(@Param("owner_id") Long owner_id,
            @Param("range_start") OffsetDateTime range_start, @Param("range_end") OffsetDateTime range_end);

    // 챗봇의 일정 목록은 그 날에 시작하는 내 일정만 포함한다.
    @Query("""
            select e from CalendarEvent e where e.owner_id = :owner_id
            and e.starts_at >= :start and e.starts_at < :end
            and (:keyword is null or locate(:keyword, e.title) > 0)
            order by e.starts_at, e.event_id
            """)
    List<CalendarEvent> findStartingInRange(@Param("owner_id") Long owner_id,
            @Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end,
            @Param("keyword") String keyword, Pageable page);

    @Query("""
            select e from CalendarEvent e where e.owner_id = :owner_id
            and e.starts_at >= :now and (:keyword is null or locate(:keyword, e.title) > 0)
            order by e.starts_at, e.event_id
            """)
    List<CalendarEvent> findUpcoming(@Param("owner_id") Long owner_id,
            @Param("now") OffsetDateTime now, @Param("keyword") String keyword, Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select e from CalendarEvent e where e.owner_id = :owner_id and e.event_id in :event_ids
            order by e.event_id
            """)
    List<CalendarEvent> findOwnedForDeletion(
            @Param("owner_id") Long owner_id, @Param("event_ids") List<Long> event_ids);
}
