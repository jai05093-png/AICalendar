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
