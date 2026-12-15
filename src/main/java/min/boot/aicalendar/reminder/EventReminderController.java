// 파일 역할 — 예약 알림 API 요청을 받아 입력을 읽고 Service를 호출한다. 주소와 HTTP 요청 방식은 매핑 어노테이션에서 확인한다.
package min.boot.aicalendar.reminder;
// 일정별 알림 예약의 등록·조회·수정·삭제 API다. URL의 일정 ID로 대상을 정한다.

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
public class EventReminderController {

    private final EventReminderService eventReminderService;

    public EventReminderController(EventReminderService eventReminderService) {
        this.eventReminderService = eventReminderService;
    }

    @PostMapping("/api/events/{event_id}/reminders")
    @ResponseStatus(HttpStatus.CREATED)
    public EventReminderCreateResponseDTO create(@PathVariable("event_id") Long event_id,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody EventReminderCreateRequestDTO request) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        EventReminder reminder = eventReminderService.create(
                event_id, credentials.getUser_id(), credentials.getCurrent_password(), request);
        return new EventReminderCreateResponseDTO(reminder.getReminder_id(), reminder.getEvent_id(),
                reminder.getMinutes_before(), reminder.getDue_at(), reminder.getStatus(),
                reminder.getAvailable_at(), reminder.getRead_at());
    }

    @GetMapping("/api/events/{event_id}/reminders")
    public ResponseEntity<List<EventReminderReadResponseDTO>> read(
            @PathVariable("event_id") Long event_id,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        List<EventReminderReadResponseDTO> reminders =
                eventReminderService.read(event_id, credentials.getUser_id(), credentials.getCurrent_password()).stream()
                        .map(reminder -> new EventReminderReadResponseDTO(reminder.getReminder_id(), reminder.getEvent_id(),
                                reminder.getMinutes_before(), reminder.getDue_at(), reminder.getStatus(),
                                reminder.getAvailable_at(), reminder.getRead_at()))
                        .toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(reminders);
    }

    @DeleteMapping("/api/events/{event_id}/reminders/{reminder_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("event_id") Long event_id, @PathVariable("reminder_id") Long reminder_id,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        eventReminderService.delete(event_id, reminder_id, credentials.getUser_id(), credentials.getCurrent_password());
    }

    @PatchMapping("/api/events/{event_id}/reminders/{reminder_id}")
    public ResponseEntity<EventReminderUpdateResponseDTO> update(
            @PathVariable("event_id") Long event_id, @PathVariable("reminder_id") Long reminder_id,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody EventReminderUpdateRequestDTO request) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        EventReminder reminder = eventReminderService.update(
                event_id, reminder_id, credentials.getUser_id(), credentials.getCurrent_password(), request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new EventReminderUpdateResponseDTO(reminder.getReminder_id(), reminder.getEvent_id(),
                        reminder.getMinutes_before(), reminder.getDue_at(), reminder.getStatus(),
                        reminder.getAvailable_at(), reminder.getRead_at()));
    }
}
