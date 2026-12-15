// 파일 역할 — 달력의 알림 목록과 읽음 요청이 도착하는 곳이다. 예약된 알림의 상태가 바뀌는 과정은 Python의 reminder_service.py를 함께 본다.
package min.boot.aicalendar.reminder;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import min.boot.aicalendar.user.CalendarSession;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// 로그인한 달력에서 알림 목록을 열거나 읽었다고 표시할 때 들어오는 웹 요청을 받는다.
@RestController
@RequestMapping("/api/calendar")
public class ReminderWebController {
    private final EventReminderService reminders;

    public ReminderWebController(EventReminderService reminders) {
        this.reminders = reminders;
    }

    @GetMapping("/reminders")
    public ResponseEntity<List<ReminderInboxItemDTO>> unread(HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(reminders.unreadForMember(CalendarSession.requireUserId(request)));
    }

    @PutMapping("/reminders/{reminder_id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@PathVariable("reminder_id") Long reminder_id, HttpServletRequest request) {
        reminders.markReadForMember(reminder_id, CalendarSession.requireWriteAccess(request));
    }

    @PostMapping("/events/{event_id}/reminders")
    @ResponseStatus(HttpStatus.CREATED)
    public EventReminderCreateResponseDTO create(@PathVariable("event_id") Long event_id,
            @RequestBody EventReminderCreateRequestDTO input, HttpServletRequest request) {
        EventReminder reminder = reminders.createForMember(event_id, CalendarSession.requireWriteAccess(request), input);
        return new EventReminderCreateResponseDTO(reminder.getReminder_id(), reminder.getEvent_id(),
                reminder.getMinutes_before(), reminder.getDue_at(), reminder.getStatus(),
                reminder.getAvailable_at(), reminder.getRead_at());
    }
}
