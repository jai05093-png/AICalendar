package min.boot.aicalendar.sleep;

// 수면 시각만 받는다. 회원 번호는 로그인 세션에서 확인한다.
public record SleepLogCreateRequestDTO(String slept_at, String woke_at) {
}
