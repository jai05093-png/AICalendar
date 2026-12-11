package min.boot.aicalendar.event;
// 하루 일정의 기준 입력값, 반복 종료일, 반복 요일과 공휴일 제외 여부를 받는다.

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

public record CalendarEventRepeatRequestDTO(
        CalendarEventUpdateRequestDTO event, LocalDate repeat_until, Boolean exclude_holidays,
        RepeatPattern repeat_pattern, Set<DayOfWeek> repeat_days) {

    public enum RepeatPattern {
        WEEKDAYS,
        DAILY,
        CUSTOM
    }
}
