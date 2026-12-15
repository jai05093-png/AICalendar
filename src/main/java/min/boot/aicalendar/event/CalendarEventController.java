// 파일 역할 — 달력 일정 API 요청을 받아 입력을 읽고 Service를 호출한다. 주소와 HTTP 요청 방식은 매핑 어노테이션에서 확인한다.
package min.boot.aicalendar.event;
// 기존 일정 단건 CRUD API의 요청을 받아 회원 확인과 저장 처리를 서비스에 맡긴다.

import min.boot.aicalendar.user.BasicMemberCredentials;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CalendarEventController {

    private final CalendarEventService calendarEventService;

    public CalendarEventController(CalendarEventService calendarEventService) {
        this.calendarEventService = calendarEventService;
    }

    @PostMapping("/api/events")
    @ResponseStatus(HttpStatus.CREATED)
    public CalendarEventCreateResponseDTO create(@RequestBody CalendarEventCreateRequestDTO request) {
        CalendarEvent event = calendarEventService.create(request);
        return new CalendarEventCreateResponseDTO(event.getEvent_id(), event.getOwner_id(), event.getTitle(),
                event.getDescription(), event.getCategory(), event.getStarts_at(), event.getEnds_at(),
                event.getVisibility(), event.getCreated_at(), event.getUpdated_at());
    }

    @GetMapping("/api/events/{event_id}")
    public ResponseEntity<CalendarEventReadResponseDTO> read(
            @PathVariable("event_id") Long event_id,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        CalendarEvent event = calendarEventService.read(
                event_id, credentials.getUser_id(), credentials.getCurrent_password());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new CalendarEventReadResponseDTO(event.getEvent_id(), event.getOwner_id(), event.getTitle(),
                        event.getDescription(), event.getCategory(), event.getStarts_at(), event.getEnds_at(),
                        event.getVisibility(), event.getCreated_at(), event.getUpdated_at()));
    }

    @PutMapping("/api/events/{event_id}")
    public ResponseEntity<CalendarEventUpdateResponseDTO> update(
            @PathVariable("event_id") Long event_id,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody CalendarEventUpdateRequestDTO request) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        CalendarEvent event = calendarEventService.update(
                event_id, credentials.getUser_id(), credentials.getCurrent_password(), request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new CalendarEventUpdateResponseDTO(event.getEvent_id(), event.getOwner_id(), event.getTitle(),
                        event.getDescription(), event.getCategory(), event.getStarts_at(), event.getEnds_at(),
                        event.getVisibility(), event.getCreated_at(), event.getUpdated_at()));
    }

    @DeleteMapping("/api/events/{event_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("event_id") Long event_id,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        BasicMemberCredentials credentials = BasicMemberCredentials.fromAuthorization(authorization);
        calendarEventService.delete(event_id, credentials.getUser_id(), credentials.getCurrent_password());
    }
}
