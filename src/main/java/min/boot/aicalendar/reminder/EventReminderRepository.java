// 파일 역할 — 예약 알림를 Oracle에서 조회하고 저장하는 통로다. JPA가 기본 처리를 제공하고, 별도 조회 조건은 여기서 찾을 수 있다.
package min.boot.aicalendar.reminder;
// 일정별 예약을 시각순으로 조회하고 수정할 예약 행에 잠금을 건다.

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventReminderRepository extends JpaRepository<EventReminder, Long> {

    @Query("""
            select r from EventReminder r
            where r.event_id = :event_id
            order by r.due_at asc, r.reminder_id asc
            """)
    List<EventReminder> findAllForEvent(@Param("event_id") Long event_id);

    @Query("""
            select new min.boot.aicalendar.reminder.ReminderInboxItemDTO(
                r.reminder_id, e.event_id, e.title, r.due_at)
            from EventReminder r, CalendarEvent e
            where e.event_id = r.event_id and e.owner_id = :user_id
                and r.status = 'AVAILABLE' and r.read_at is null and e.ends_at > :now
            order by r.due_at, r.reminder_id
            """)
    List<ReminderInboxItemDTO> findUnread(@Param("user_id") Long user_id, @Param("now") OffsetDateTime now);

    @Modifying
    @Query("""
            update EventReminder r set r.read_at = :now
            where r.reminder_id = :reminder_id and r.status = 'AVAILABLE' and r.read_at is null
                and exists (select 1 from CalendarEvent e where e.event_id = r.event_id
                    and e.owner_id = :user_id and e.ends_at > :now)
            """)
    int markRead(@Param("reminder_id") Long reminder_id, @Param("user_id") Long user_id,
            @Param("now") OffsetDateTime now);

    @Query("""
            select count(r) from EventReminder r, CalendarEvent e
            where e.event_id = r.event_id and e.owner_id = :user_id
                and r.reminder_id = :reminder_id and r.read_at is not null
            """)
    long countReadByOwner(@Param("reminder_id") Long reminder_id, @Param("user_id") Long user_id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select r from EventReminder r
            where r.event_id = :event_id and r.status = 'PENDING' and r.read_at is null
            order by r.reminder_id
            """)
    List<EventReminder> findPendingForUpdate(@Param("event_id") Long event_id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select r from EventReminder r
            where r.event_id = :event_id and r.reminder_id = :reminder_id
            """)
    Optional<EventReminder> findForUpdate(@Param("event_id") Long event_id, @Param("reminder_id") Long reminder_id);
}
