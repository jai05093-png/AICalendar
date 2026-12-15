// 파일 역할 — 수면 요약 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 average_minutes, recorded_days 선언부터 읽는다.
package min.boot.aicalendar.sleep;

// 기록이 없으면 평균은 null, 기록 일수는 0이다.
public record SleepSummaryResponseDTO(Double average_minutes, int recorded_days) {
}
