// 파일 역할 — 예약 알림 등록 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 minutes_before 선언부터 읽는다.
package min.boot.aicalendar.reminder;
// 일정 시작 몇 분 전에 알림을 예약할지 입력받는다.

import java.math.BigDecimal;

public record EventReminderCreateRequestDTO(BigDecimal minutes_before) {
}
