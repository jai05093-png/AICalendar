// 파일 역할 — 기존 달력 화면과 웹 달력에서 사용하는 요청의 진입점이다. 일정 업무 규칙은 CalendarEventService에서 이어서 읽는다.
package min.boot.aicalendar.event;
// 웹 캘린더의 기간 조회와 편집 API다. 회원 ID는 HTTP 세션에서 읽는다.

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import min.boot.aicalendar.user.CalendarSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/calendar/events")
public class CalendarWebController {

    private final CalendarEventService calendarEventService;
    private final KoreanHolidays koreanHolidays;

    public CalendarWebController(CalendarEventService calendarEventService, KoreanHolidays koreanHolidays) {
        this.calendarEventService = calendarEventService;
        this.koreanHolidays = koreanHolidays;
    }

    @GetMapping
    public ResponseEntity<List<CalendarEventReadResponseDTO>> read(
            @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime start,
            @RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime end,
            HttpServletRequest request) {
        // 조회 대상 회원은 요청 파라미터가 아니라 로그인 세션에서 결정한다.
        Long owner_id = CalendarSession.requireUserId(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(calendarEventService.readRange(owner_id, start, end).stream()
                        .map(this::toResponse).toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CalendarEventReadResponseDTO create(@RequestBody CalendarEventUpdateRequestDTO input, HttpServletRequest request) {
        // 요청 본문에서는 일정 입력값만 받고, 저장할 owner_id는 세션에서 가져온다.
        return toResponse(calendarEventService.createForMember(CalendarSession.requireWriteAccess(request), input));
    }

    @GetMapping("/shared/{owner_id}")
    public ResponseEntity<CalendarEventService.FriendScheduleWeek> readFriend(
            @PathVariable("owner_id") Long owner_id,
            @RequestParam(value = "week", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
            HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(calendarEventService.readFriendWeek(CalendarSession.requireUserId(request), owner_id, week));
    }

    @GetMapping("/holidays")
    public Map<LocalDate, String> holidays(HttpServletRequest request) {
        CalendarSession.requireUserId(request);
        return koreanHolidays.dates();
    }

    @PostMapping("/repeat")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Integer> repeat(@RequestBody CalendarEventRepeatRequestDTO input, HttpServletRequest request) {
        int count = calendarEventService.createRecurringEvents(CalendarSession.requireWriteAccess(request), input);
        return Map.of("created_count", count);
    }

    @PutMapping("/{event_id}")
    public CalendarEventReadResponseDTO update(@PathVariable("event_id") Long event_id,
            @RequestBody CalendarEventUpdateRequestDTO input, HttpServletRequest request) {
        return toResponse(calendarEventService.updateForMember(event_id, CalendarSession.requireWriteAccess(request), input));
    }

    @DeleteMapping("/{event_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("event_id") Long event_id, HttpServletRequest request) {
        calendarEventService.deleteForMember(event_id, CalendarSession.requireWriteAccess(request));
    }

    @PostMapping("/bulk-delete")
    public CalendarEventBulkDeleteResponseDTO deleteSelected(
            @RequestBody CalendarEventBulkDeleteRequestDTO input, HttpServletRequest request) {
        int count = calendarEventService.deleteSelectedForMember(
                CalendarSession.requireWriteAccess(request), input.event_ids());
        return new CalendarEventBulkDeleteResponseDTO(count);
    }

    private CalendarEventReadResponseDTO toResponse(CalendarEvent event) {
        return new CalendarEventReadResponseDTO(event.getEvent_id(), event.getOwner_id(), event.getTitle(),
                event.getDescription(), event.getCategory(), event.getStarts_at(), event.getEnds_at(),
                event.getVisibility(), event.getCreated_at(), event.getUpdated_at());
    }
}
