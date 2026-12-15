// 파일 역할 — 웹의 수면 기록·요약·챗봇 요청이 들어오는 곳이다. Oracle에서 필요한 자료를 준비하는 Service와 Python에 보내는 Client를 여기서 찾을 수 있다.
package min.boot.aicalendar.sleep;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.Year;
import java.time.ZoneId;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.servlet.http.HttpServletRequest;
import min.boot.aicalendar.event.CalendarEventService;
import min.boot.aicalendar.event.CalendarEventService.ScheduleSearch;
import min.boot.aicalendar.user.CalendarSession;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class SleepLogController {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final Pattern SCHEDULE_DATE = Pattern.compile(
            "(?<![0-9+-])(?:([0-9]+)\\s*년\\s*)?([0-9]+)\\s*월\\s*([0-9]+)\\s*일");
    private static final Pattern SCHEDULE_RANGE = Pattern.compile(SCHEDULE_DATE.pattern()
            + "\\s*부터\\s*(?:([0-9]+)\\s*년\\s*)?(?:([0-9]+)\\s*월\\s*)?([0-9]+)\\s*일\\s*까지");
    private static final Pattern RELATIVE_PERIOD = Pattern.compile("오늘|내일|이번\\s*주|다음\\s*주|이번\\s*달|다음\\s*달");
    private static final Pattern WHEN_QUESTION = Pattern.compile("^\\s*(?:은|는|이)?\\s*언제");
    private static final Pattern EVENT_COUNT = Pattern.compile("^\\s*(?:은|는|이|을)?\\s*([+-]?[0-9]+)\\s*(?:개|건)");
    private final SleepLogService sleepLogService;
    private final SleepSummaryClient sleepSummaryClient;
    private final CalendarEventService calendarEventService;

    public SleepLogController(SleepLogService sleepLogService, SleepSummaryClient sleepSummaryClient,
            CalendarEventService calendarEventService) {
        this.sleepLogService = sleepLogService;
        this.sleepSummaryClient = sleepSummaryClient;
        this.calendarEventService = calendarEventService;
    }

    // 달력이 요약을 요청하면 현재 회원의 기록을 조회해 Python 계산 API에 전달한다.
    @GetMapping("/api/calendar/sleep-summary")
    public ResponseEntity<SleepSummaryResponseDTO> summary(HttpServletRequest request) {
        Long user_id = CalendarSession.requireUserId(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(sleepSummaryClient.summarize(sleepLogService.readRecentPeriods(user_id)));
    }

    // 질문의 종류에 따라 수면 기록이나 일정 정보를 준비하고 해당 답변 API에 전달한다.
    @PostMapping({"/api/calendar/chat", "/api/calendar/sleep-chat"})
    public ResponseEntity<SleepChatResponseDTO> chat(
            @RequestBody SleepChatRequestDTO input, HttpServletRequest request) {
        Long user_id = CalendarSession.requireWriteAccess(request);
        String question = input.question() == null ? "" : input.question().strip();
        if (question.isEmpty() || question.length() > 250) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "질문은 1~250자로 입력해 주세요.");
        }
        int scheduleWord = question.lastIndexOf("일정");
        SleepChatResponseDTO answer = readScheduleQuestion(user_id, question, scheduleWord);
        if (answer == null) {
            String compact = question.replaceAll("\\s+", "");
            boolean compareWeeks = compact.contains("이번주") && compact.contains("지난주")
                    && compact.contains("수면") && (compact.contains("평균") || compact.contains("비교"));
            answer = compareWeeks
                    ? sleepSummaryClient.compareWeeks(sleepLogService.readWeeklyComparison(user_id))
                    : sleepSummaryClient.chat(question, sleepLogService.readRecentPeriods(user_id));
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(answer);
    }

    private SleepChatResponseDTO readScheduleQuestion(Long user_id, String question, int scheduleWord) {
        if (scheduleWord < 0) {
            return null;
        }
        String suffix = question.substring(scheduleWord + "일정".length());
        if (java.util.stream.Stream.of("등록", "추가", "수정", "삭제", "취소", "변경").anyMatch(suffix::contains)) {
            return null;
        }
        String subject = question.substring(0, scheduleWord);
        Matcher range = SCHEDULE_RANGE.matcher(subject);
        if (range.find()) {
            return answerDateRangeSchedule(user_id, range, parseSearch(subject.substring(range.end())));
        }
        Matcher date = SCHEDULE_DATE.matcher(subject);
        if (date.find()) {
            String afterDate = subject.substring(date.end());
            if (afterDate.stripLeading().startsWith("부터") || afterDate.contains("일까지")) {
                return invalidScheduleRange();
            }
            return answerDateSchedule(user_id, date, parseSearch(afterDate));
        }

        Matcher relative = RELATIVE_PERIOD.matcher(subject);
        boolean hasRelativePeriod = relative.find();
        if (!hasRelativePeriod && subject.strip().equals("다음")) {
            Matcher requestedCount = EVENT_COUNT.matcher(suffix);
            int limit = 1;
            if (requestedCount.find()) {
                String count = requestedCount.group(1);
                if (!count.equals("1") && !count.equals("3")) {
                    return new SleepChatResponseDTO(
                            "다음 일정은 한 건 또는 최대 3건까지 조회할 수 있어요. ‘다음 일정 3개 알려줘’라고 입력해 보세요.",
                            "unsupported_count");
                }
                limit = count.equals("3") ? 3 : 1;
            }
            return sleepSummaryClient.upcomingSchedule(calendarEventService.readUpcomingSchedule(user_id, null, limit));
        }
        if (WHEN_QUESTION.matcher(suffix).find() && (!hasRelativePeriod || relative.start() != 0)) {
            String keyword = subject.strip();
            if (!keyword.isEmpty()) {
                return sleepSummaryClient.upcomingSchedule(calendarEventService.readUpcomingSchedule(user_id, keyword, 1));
            }
        }
        if (!hasRelativePeriod) {
            return null;
        }
        String period = relative.group().replaceAll("\\s+", "");
        ScheduleSearch search = parseSearch(subject.substring(relative.end()));
        return switch (period) {
            case "오늘", "내일" -> sleepSummaryClient.daySchedule(
                    calendarEventService.readDaySchedule(user_id, period.equals("내일") ? 1 : 0, search));
            case "이번주", "다음주" -> sleepSummaryClient.weekSchedule(
                    calendarEventService.readWeekSchedule(user_id, period.equals("다음주") ? 1 : 0, search));
            case "이번달", "다음달" -> sleepSummaryClient.monthSchedule(
                    calendarEventService.readMonthSchedule(user_id, period.equals("다음달") ? 1 : 0, search));
            default -> throw new IllegalStateException("지원하지 않는 조회 기간");
        };
    }

    private static ScheduleSearch parseSearch(String subject) {
        // 제목 내부의 공백은 보존하고 조회 명령인 '첫'만 제목에서 분리한다.
        String keyword = subject.strip().replaceFirst("^의(?:\\s+|$)", "");
        boolean firstOnly = keyword.equals("첫") || keyword.matches("첫\\s+.*|.*\\s+첫");
        if (firstOnly) {
            keyword = keyword.replaceFirst("^첫(?:\\s+|$)|\\s+첫$", "").strip();
        }
        if (keyword.equals("전체") || keyword.equals("모든")) {
            keyword = "";
        }
        return new ScheduleSearch(keyword.isBlank() ? null : keyword, firstOnly);
    }

    private SleepChatResponseDTO answerDateSchedule(Long user_id, Matcher dateMatch, ScheduleSearch search) {
        LocalDate date;
        try {
            date = parseScheduleDate(dateMatch.group(1), dateMatch.group(2), dateMatch.group(3), Year.now(SEOUL).getValue());
        } catch (DateTimeException | NumberFormatException exception) {
            return new SleepChatResponseDTO("날짜를 다시 확인해 주세요. 예를 들어 12월 24일 일정이라고 입력해 주세요.", "invalid_date");
        }
        return sleepSummaryClient.daySchedule(calendarEventService.readDateSchedule(user_id, date, search));
    }

    private SleepChatResponseDTO answerDateRangeSchedule(Long user_id, Matcher range, ScheduleSearch search) {
        LocalDate start;
        LocalDate end;
        try {
            start = parseScheduleDate(range.group(1), range.group(2), range.group(3), Year.now(SEOUL).getValue());
            // 종료 월과 연도를 생략하면 시작 날짜의 월과 연도를 사용한다.
            String endMonth = range.group(5) == null ? Integer.toString(start.getMonthValue()) : range.group(5);
            end = parseScheduleDate(range.group(4), endMonth, range.group(6), start.getYear());
        } catch (DateTimeException | NumberFormatException exception) {
            return invalidScheduleRange();
        }
        if (end.isBefore(start)) {
            return invalidScheduleRange();
        }
        return sleepSummaryClient.dateRangeSchedule(calendarEventService.readDateRangeSchedule(user_id, start, end, search));
    }

    private static LocalDate parseScheduleDate(String yearText, String monthText, String dayText, int defaultYear) {
        int year = yearText == null ? defaultYear : Integer.parseInt(yearText);
        if (year < 1 || year > 9999) {
            throw new DateTimeException("지원하지 않는 연도");
        }
        return LocalDate.of(year, Integer.parseInt(monthText), Integer.parseInt(dayText));
    }

    private static SleepChatResponseDTO invalidScheduleRange() {
        return new SleepChatResponseDTO(
                "기간을 다시 확인해 주세요. 예를 들어 12월 24일부터 26일까지 일정이라고 입력해 주세요.",
                "invalid_date_range");
    }

    // 수면 관리 목록과 요약은 사용 목적이 다르다. 여기는 수정할 개별 기록을 조회한다.
    @GetMapping("/api/calendar/sleep-logs")
    public ResponseEntity<List<SleepLogRecordDTO>> recentLogs(
            @RequestParam(name = "range", defaultValue = "RECENT") SleepLogService.LogRange range,
            HttpServletRequest request) {
        Long user_id = CalendarSession.requireUserId(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(sleepLogService.readLogs(user_id, range));
    }

    @PutMapping("/api/calendar/sleep-logs/{sleep_log_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable Long sleep_log_id, @RequestBody SleepLogCreateRequestDTO input,
            HttpServletRequest request) {
        sleepLogService.update(CalendarSession.requireWriteAccess(request), sleep_log_id, input);
    }

    @DeleteMapping("/api/calendar/sleep-logs/{sleep_log_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long sleep_log_id, HttpServletRequest request) {
        sleepLogService.delete(CalendarSession.requireWriteAccess(request), sleep_log_id);
    }

    @PostMapping("/api/calendar/sleep-logs")
    @ResponseStatus(HttpStatus.CREATED)
    public SleepLogCreateResponseDTO create(@RequestBody SleepLogCreateRequestDTO input, HttpServletRequest request) {
        return sleepLogService.create(CalendarSession.requireWriteAccess(request), input);
    }
}
