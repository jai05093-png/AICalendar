// 파일 역할 — 달력 일정에 적용할 업무 규칙을 담는다. Controller가 넘긴 요청을 검토하고 저장·조회가 필요하면 Repository를 호출한다.
package min.boot.aicalendar.event;
// 일정 입력값과 소유권을 검사하고, 일반 일정·반복 일정·일괄 삭제를 트랜잭션으로 처리한다.

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import min.boot.aicalendar.event.CalendarEventRepeatRequestDTO.RepeatPattern;
import min.boot.aicalendar.friendship.FriendshipRepository;
import min.boot.aicalendar.user.AppUserService;
import min.boot.aicalendar.reminder.EventReminderRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// 일정 등록·조회·수정·삭제의 규칙을 적용한 뒤 Repository에 Oracle 작업을 맡긴다.
@Service
public class CalendarEventService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final CalendarEventRepository calendarEventRepository;
    private final AppUserService appUserService;
    private final KoreanHolidays koreanHolidays;
    private final EventReminderRepository reminderRepository;
    private final FriendshipRepository friendshipRepository;

    public CalendarEventService(CalendarEventRepository calendarEventRepository, AppUserService appUserService,
            KoreanHolidays koreanHolidays, EventReminderRepository reminderRepository,
            FriendshipRepository friendshipRepository) {
        this.calendarEventRepository = calendarEventRepository;
        this.appUserService = appUserService;
        this.koreanHolidays = koreanHolidays;
        this.reminderRepository = reminderRepository;
        this.friendshipRepository = friendshipRepository;
    }

    @Transactional
    public CalendarEvent create(CalendarEventCreateRequestDTO request) {
        if (request.owner_id() == null || request.owner_id() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "일정 소유자 ID를 확인해 주세요.");
        }

        CalendarEvent event = newEvent(request.owner_id(), new CalendarEventUpdateRequestDTO(
                request.title(), request.description(), request.category(),
                request.starts_at(), request.ends_at(), request.visibility()));
        // 요청의 owner_id에 해당하는 회원의 비밀번호를 확인한 뒤 일정을 저장한다.
        appUserService.checkCurrentPassword(request.owner_id(), request.current_password());
        return calendarEventRepository.saveAndFlush(event);
    }

    @Transactional
    public CalendarEvent createForMember(Long owner_id, CalendarEventUpdateRequestDTO request) {
        return calendarEventRepository.saveAndFlush(newEvent(owner_id, request));
    }

    @Transactional
    public int createRecurringEvents(Long owner_id, CalendarEventRepeatRequestDTO request) {
        if (request.event() == null || request.repeat_until() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "일정과 반복 종료일을 입력해 주세요.");
        }
        CalendarEvent template = newEvent(owner_id, request.event());
        ZonedDateTime firstStart = template.getStarts_at().atZoneSameInstant(SEOUL);
        LocalDate firstDate = firstStart.toLocalDate();
        LocalDate repeatUntil = request.repeat_until();
        if (repeatUntil.isBefore(firstDate) || repeatUntil.isAfter(firstDate.plusYears(2))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "반복 종료일은 시작일부터 2년 이내로 선택해 주세요.");
        }
        // 반복 유형을 생략한 기존 요청은 이전과 동일하게 월~금 반복으로 처리한다.
        RepeatPattern pattern = request.repeat_pattern() == null ? RepeatPattern.WEEKDAYS : request.repeat_pattern();
        Set<DayOfWeek> selectedDays = switch (pattern) {
            case WEEKDAYS -> EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);
            case DAILY -> EnumSet.allOf(DayOfWeek.class);
            case CUSTOM -> request.repeat_days();
        };
        if (selectedDays == null || selectedDays.isEmpty() || selectedDays.stream().anyMatch(day -> day == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "반복할 요일을 한 개 이상 선택해 주세요.");
        }
        boolean excludeHolidays = request.exclude_holidays() == null
                ? pattern == RepeatPattern.WEEKDAYS : request.exclude_holidays();
        if (excludeHolidays && (!koreanHolidays.covers(firstDate) || !koreanHolidays.covers(repeatUntil))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "공휴일 제외는 2026~2027년 일정에 사용할 수 있어요.");
        }

        Duration duration = Duration.between(template.getStarts_at(), template.getEnds_at());
        List<CalendarEvent> occurrences = new ArrayList<>();
        // 요일과 공휴일은 한국 날짜를 기준으로 판단하고, 각 일정의 길이는 유지한다.
        for (LocalDate date = firstDate; !date.isAfter(repeatUntil); date = date.plusDays(1)) {
            if (!selectedDays.contains(date.getDayOfWeek())
                    || (excludeHolidays && koreanHolidays.dates().containsKey(date))) {
                continue;
            }
            OffsetDateTime start = date.atTime(firstStart.toLocalTime()).atZone(SEOUL).toOffsetDateTime();
            occurrences.add(new CalendarEvent(owner_id, template.getTitle(), template.getDescription(),
                    template.getCategory(), start, start.plus(duration), template.getVisibility()));
        }
        if (occurrences.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "선택한 기간에 반복 조건에 맞는 날짜가 없습니다.");
        }
        // 반복 결과는 날짜별 일정으로 저장하며 모든 INSERT를 같은 트랜잭션에서 처리한다.
        calendarEventRepository.saveAllAndFlush(occurrences);
        return occurrences.size();
    }

    private CalendarEvent newEvent(Long owner_id, CalendarEventUpdateRequestDTO request) {
        String title = requiredTitle(request.title());
        String description = optionalText(request.description(), 1000, "설명");
        String category = optionalText(request.category(), 50, "분류");
        checkTimeRange(request.starts_at(), request.ends_at());
        String visibility = request.visibility() == null ? "PRIVATE" : request.visibility();
        checkVisibility(visibility);
        return new CalendarEvent(owner_id, title, description, category,
                request.starts_at(), request.ends_at(), visibility);
    }

    @Transactional(readOnly = true)
    public FriendScheduleWeek readFriendWeek(Long viewer, Long owner, LocalDate date) {
        if (friendshipRepository.countAcceptedBetween(viewer, owner) == 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "수락한 친구의 공개 일정만 볼 수 있어요.");
        }
        LocalDate monday = (date == null ? LocalDate.now(SEOUL) : date)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        var events = calendarEventRepository.findSharedRange(viewer, owner,
                monday.atStartOfDay(SEOUL).toOffsetDateTime(),
                monday.plusWeeks(1).atStartOfDay(SEOUL).toOffsetDateTime());
        return new FriendScheduleWeek(monday, monday.plusDays(6), events);
    }

    public record FriendScheduleWeek(LocalDate start, LocalDate end, List<FriendCalendarEventDTO> events) {
    }

    @Transactional(readOnly = true)
    public List<CalendarEvent> readRange(Long owner_id, OffsetDateTime start, OffsetDateTime end) {
        checkTimeRange(start, end);
        if (end.isAfter(start.plusDays(45))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "조회 기간은 45일 이하여야 합니다.");
        }
        return calendarEventRepository.findInRange(owner_id, start, end);
    }

    @Transactional(readOnly = true)
    public DaySchedule readDaySchedule(Long owner_id, int daysAhead, ScheduleSearch search) {
        return readDaySchedule(owner_id, LocalDate.now(SEOUL).plusDays(daysAhead), daysAhead, search);
    }

    @Transactional(readOnly = true)
    public DaySchedule readDateSchedule(Long owner_id, LocalDate date, ScheduleSearch search) {
        return readDaySchedule(owner_id, date, -1, search);
    }

    private DaySchedule readDaySchedule(Long owner_id, LocalDate date, int dayOffset, ScheduleSearch search) {
        var events = readStartingSchedule(owner_id, date, date.plusDays(1), search);
        return new DaySchedule(date.toString(), dayOffset, search.firstOnly(), search.keyword(), events);
    }

    @Transactional(readOnly = true)
    public WeekSchedule readWeekSchedule(Long owner_id, int weeksAhead, ScheduleSearch search) {
        LocalDate monday = LocalDate.now(SEOUL).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .plusWeeks(weeksAhead);
        var events = readStartingSchedule(owner_id, monday, monday.plusWeeks(1), search);
        return new WeekSchedule(monday.toString(), monday.plusDays(6).toString(), weeksAhead,
                search.firstOnly(), search.keyword(), events);
    }

    @Transactional(readOnly = true)
    public MonthSchedule readMonthSchedule(Long owner_id, int monthsAhead, ScheduleSearch search) {
        LocalDate first = LocalDate.now(SEOUL).withDayOfMonth(1).plusMonths(monthsAhead);
        LocalDate endExclusive = first.plusMonths(1);
        var events = readStartingSchedule(owner_id, first, endExclusive, search);
        return new MonthSchedule(first.toString(), endExclusive.minusDays(1).toString(), monthsAhead,
                search.firstOnly(), search.keyword(), events);
    }

    public record MonthSchedule(String start_date, String end_date, int month_offset,
                                boolean first_only, String keyword, List<ScheduleEvent> events) {
    }

    @Transactional(readOnly = true)
    public DateRangeSchedule readDateRangeSchedule(Long owner_id, LocalDate start, LocalDate end, ScheduleSearch search) {
        var events = readStartingSchedule(owner_id, start, end.plusDays(1), search);
        return new DateRangeSchedule(start.toString(), end.toString(), search.firstOnly(), search.keyword(), events);
    }

    public record DateRangeSchedule(String start_date, String end_date, boolean first_only, String keyword,
                                    List<ScheduleEvent> events) {
    }

    @Transactional(readOnly = true)
    public UpcomingSchedule readUpcomingSchedule(Long owner_id, String keyword, int limit) {
        // 이미 시작한 일정은 제외하고 Oracle에서 시작 시각순으로 요청 건수만 가져온다.
        var events = calendarEventRepository.findUpcoming(
                        owner_id, OffsetDateTime.now(SEOUL), keyword, PageRequest.of(0, limit))
                .stream()
                .map(item -> new ScheduleEvent(item.getTitle(), item.getStarts_at()))
                .toList();
        return new UpcomingSchedule(keyword, limit, events);
    }

    public record UpcomingSchedule(String keyword, int limit, List<ScheduleEvent> events) {
    }

    private List<ScheduleEvent> readStartingSchedule(
            Long owner_id, LocalDate from, LocalDate until, ScheduleSearch search) {
        // 종료 경계의 자정에 시작하는 일정은 다음 조회 구간에 포함된다.
        OffsetDateTime start = from.atStartOfDay(SEOUL).toOffsetDateTime();
        OffsetDateTime end = until.atStartOfDay(SEOUL).toOffsetDateTime();
        var page = search.firstOnly() ? PageRequest.of(0, 1) : Pageable.unpaged();
        return calendarEventRepository.findStartingInRange(owner_id, start, end, search.keyword(), page).stream()
                .map(event -> new ScheduleEvent(event.getTitle(), event.getStarts_at()))
                .toList();
    }

    public record WeekSchedule(String start_date, String end_date, int week_offset,
                               boolean first_only, String keyword, List<ScheduleEvent> events) {
    }

    public record DaySchedule(String date, int day_offset, boolean first_only, String keyword,
                              List<ScheduleEvent> events) {
    }

    public record ScheduleSearch(String keyword, boolean firstOnly) {
    }

    public record ScheduleEvent(String title, OffsetDateTime starts_at) {
    }

    @Transactional(readOnly = true)
    public CalendarEvent read(Long event_id, Long owner_id, String current_password) {
        return findOwnedEvent(event_id, owner_id, current_password);
    }

    @Transactional(readOnly = true)
    public CalendarEvent readForMember(Long event_id, Long owner_id) {
        return findByOwner(event_id, owner_id);
    }

    @Transactional
    public CalendarEvent update(Long event_id, Long owner_id, String current_password,
            CalendarEventUpdateRequestDTO request) {
        appUserService.checkBasicPassword(owner_id, current_password);
        return updateForMember(event_id, owner_id, request);
    }

    @Transactional
    public CalendarEvent updateForMember(Long event_id, Long owner_id, CalendarEventUpdateRequestDTO request) {
        CalendarEvent event = findByOwner(event_id, owner_id);
        String title = requiredTitle(request.title());
        String description = optionalText(request.description(), 1000, "설명");
        String category = optionalText(request.category(), 50, "분류");
        checkTimeRange(request.starts_at(), request.ends_at());
        checkVisibility(request.visibility());

        // 발송 전 예약만 새 시작 시각을 따라간다. 읽은 예약은 되살리지 않는다.
        if (!event.getStarts_at().isEqual(request.starts_at())) {
            for (var reminder : reminderRepository.findPendingForUpdate(event_id)) {
                reminder.moveWithEvent(request.starts_at());
            }
        }
        // 일정과 알림 변경은 한 트랜잭션에서 저장한다.
        event.updateDetails(title, description, category, request.starts_at(), request.ends_at(), request.visibility());
        return event;
    }

    @Transactional
    public void delete(Long event_id, Long owner_id, String current_password) {
        appUserService.checkBasicPassword(owner_id, current_password);
        deleteForMember(event_id, owner_id);
    }

    @Transactional
    public void deleteForMember(Long event_id, Long owner_id) {
        CalendarEvent event = findByOwner(event_id, owner_id);
        // Oracle의 ON DELETE CASCADE가 이 일정에 연결된 알림을 함께 삭제한다.
        calendarEventRepository.delete(event);
    }

    @Transactional
    public int deleteSelectedForMember(Long owner_id, List<Long> event_ids) {
        if (event_ids == null || event_ids.isEmpty() || event_ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "삭제할 일정을 선택해 주세요.");
        }

        // 중복 ID를 한 건으로 처리하고, 확인한 본인 일정의 수가 요청과 맞을 때만 삭제한다.
        List<Long> selectedIds = event_ids.stream().distinct().toList();
        List<CalendarEvent> selected = calendarEventRepository.findOwnedForDeletion(owner_id, selectedIds);
        // 삭제를 시작하기 전에 선택한 일정 전부의 존재와 소유권을 확인한다.
        if (selected.size() != selectedIds.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "삭제할 일정 중 일부를 찾을 수 없습니다.");
        }
        calendarEventRepository.deleteAll(selected);
        return selected.size();
    }

    private CalendarEvent findOwnedEvent(Long event_id, Long owner_id, String current_password) {
        appUserService.checkBasicPassword(owner_id, current_password);
        return findByOwner(event_id, owner_id);
    }

    private CalendarEvent findByOwner(Long event_id, Long owner_id) {
        // 다른 회원의 일정도 조회 대상에서 제외해 존재 여부를 드러내지 않는다.
        return calendarEventRepository.findById(event_id)
                .filter(event -> owner_id.equals(event.getOwner_id()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "일정을 찾을 수 없습니다."));
    }

    private String requiredTitle(String value) {
        String title = optionalText(value, 200, "제목");
        if (title == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "일정 제목을 입력해 주세요.");
        }
        return title;
    }

    private void checkTimeRange(OffsetDateTime starts_at, OffsetDateTime ends_at) {
        if (starts_at == null || ends_at == null || !ends_at.isAfter(starts_at)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "종료 시각은 시작 시각보다 늦어야 합니다.");
        }
    }

    private void checkVisibility(String visibility) {
        if (!"PRIVATE".equals(visibility) && !"FRIENDS".equals(visibility)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "공개 범위는 PRIVATE 또는 FRIENDS여야 합니다.");
        }
    }

    private String optionalText(String value, int maxLength, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.strip();
        if (text.codePointCount(0, text.length()) > maxLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + "은(는) 최대 " + maxLength + "자입니다.");
        }
        return text;
    }
}
