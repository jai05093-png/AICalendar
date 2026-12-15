// 파일 역할 — 달력 일정 반복 등록 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 event, repeat_until, exclude_holidays, repeat_pattern, repeat_days 선언부터 읽는다.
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
