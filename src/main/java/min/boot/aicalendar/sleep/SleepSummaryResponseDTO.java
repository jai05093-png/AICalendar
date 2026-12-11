package min.boot.aicalendar.sleep;

// 기록이 없으면 평균은 null, 기록 일수는 0이다.
public record SleepSummaryResponseDTO(Double average_minutes, int recorded_days) {
}
