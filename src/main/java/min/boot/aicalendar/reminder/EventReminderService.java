// 파일 역할 — 예약 알림에 적용할 업무 규칙을 담는다. Controller가 넘긴 요청을 검토하고 저장·조회가 필요하면 Repository를 호출한다.
package min.boot.aicalendar.reminder;
// 일정 소유권을 확인한 뒤 알림 예약 시각을 계산하고 저장하거나 변경한다.

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;

import min.boot.aicalendar.event.CalendarEvent;
import min.boot.aicalendar.event.CalendarEventService;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EventReminderService {

    private final EventReminderRepository eventReminderRepository;
    private final CalendarEventService calendarEventService;

    public EventReminderService(EventReminderRepository eventReminderRepository, CalendarEventService calendarEventService) {
        this.eventReminderRepository = eventReminderRepository;
        this.calendarEventService = calendarEventService;
    }

    @Transactional
    public EventReminder create(Long event_id, Long user_id, String current_password, EventReminderCreateRequestDTO request) {
        return createForEvent(calendarEventService.read(event_id, user_id, current_password), request);
    }

    @Transactional
    public EventReminder createForMember(Long event_id, Long user_id, EventReminderCreateRequestDTO request) {
        return createForEvent(calendarEventService.readForMember(event_id, user_id), request);
    }

    @Transactional(readOnly = true)
    public List<ReminderInboxItemDTO> unreadForMember(Long user_id) {
        return eventReminderRepository.findUnread(user_id, OffsetDateTime.now());
    }

    @Transactional
    public void markReadForMember(Long reminder_id, Long user_id) {
        int updated = eventReminderRepository.markRead(reminder_id, user_id, OffsetDateTime.now());
        if (updated == 0 && eventReminderRepository.countReadByOwner(reminder_id, user_id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "확인할 알림을 찾을 수 없습니다.");
        }
    }

    private EventReminder createForEvent(CalendarEvent event, EventReminderCreateRequestDTO request) {
        Long event_id = event.getEvent_id();
        int minutes_before = parseMinutesBefore(request.minutes_before());
        // 시작 시각에서 간격을 빼 예약 시각을 구한다. 이 메서드는 예약을 저장한다.
        OffsetDateTime due_at = calculateDueAt(event.getStarts_at(), minutes_before);
        try {
            return eventReminderRepository.saveAndFlush(new EventReminder(event_id, minutes_before, due_at));
        } catch (DataIntegrityViolationException exception) {
            throw translateSaveFailure(exception);
        }
    }

    @Transactional(readOnly = true)
    public List<EventReminder> read(Long event_id, Long user_id, String current_password) {
        // 알림 목록을 조회하기 전에 일정의 존재와 소유자 권한을 확인한다.
        calendarEventService.read(event_id, user_id, current_password);
        return eventReminderRepository.findAllForEvent(event_id);
    }

    @Transactional
    public void delete(Long event_id, Long reminder_id, Long user_id, String current_password) {
        calendarEventService.read(event_id, user_id, current_password);
        // 알림 ID가 존재해도 URL의 일정에 속한 경우에만 삭제한다.
        EventReminder reminder = eventReminderRepository.findById(reminder_id)
                .filter(candidate -> event_id.equals(candidate.getEvent_id()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "일정의 알림을 찾을 수 없습니다."));
        eventReminderRepository.delete(reminder);
    }

    @Transactional
    public EventReminder update(Long event_id, Long reminder_id, Long user_id, String current_password,
            EventReminderUpdateRequestDTO request) {
        CalendarEvent event = calendarEventService.read(event_id, user_id, current_password);
        int minutes_before = parseMinutesBefore(request.minutes_before());
        // 잠금을 얻은 뒤 상태와 일정 시작 시각을 기준으로 예약 변경을 검사한다.
        EventReminder reminder = eventReminderRepository.findForUpdate(event_id, reminder_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "일정의 알림을 찾을 수 없습니다."));
        if (!"PENDING".equals(reminder.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "대기 중인 알림만 수정할 수 있습니다.");
        }
        OffsetDateTime due_at = calculateDueAt(event.getStarts_at(), minutes_before);
        reminder.changeSchedule(minutes_before, due_at);
        try {
            eventReminderRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw translateSaveFailure(exception);
        }
        return reminder;
    }

    private OffsetDateTime calculateDueAt(OffsetDateTime starts_at, int minutes_before) {
        if (!starts_at.isAfter(OffsetDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이미 시작한 일정의 알림은 예약할 수 없습니다.");
        }
        // 알림 시각이 이미 지난 예약도 일정 시작 전이면 PENDING으로 보관한다.
        return starts_at.minusMinutes(minutes_before);
    }

    private RuntimeException translateSaveFailure(DataIntegrityViolationException exception) {
        if (exception.getCause() instanceof ConstraintViolationException violation) {
            if (violation.getErrorCode() == 2291) {
                return new ResponseStatusException(HttpStatus.NOT_FOUND, "일정을 찾을 수 없습니다.", exception);
            }
            String constraintName = violation.getConstraintName();
            if (violation.getErrorCode() == 1 && constraintName != null) {
                String name = constraintName.replace("\"", "").toUpperCase(Locale.ROOT);
                if (name.equals("UQ_EVENT_REMINDER_OFFSET") || name.endsWith(".UQ_EVENT_REMINDER_OFFSET")) {
                    return new ResponseStatusException(HttpStatus.CONFLICT, "같은 간격의 알림이 이미 있습니다.", exception);
                }
            }
        }
        return exception;
    }

    private int parseMinutesBefore(BigDecimal value) {
        if (value != null && value.signum() >= 0 && value.compareTo(BigDecimal.valueOf(999_999_999)) <= 0) {
            try {
                return value.intValueExact();
            } catch (ArithmeticException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "알림 간격은 정수로 입력해 주세요.");
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "알림 간격은 0~999999999분으로 입력해 주세요.");
    }
}
