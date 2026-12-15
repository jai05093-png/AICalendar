// 파일 역할 — 수면 기록 등록 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 slept_at, woke_at 선언부터 읽는다.
package min.boot.aicalendar.sleep;

// 수면 시각만 받는다. 회원 번호는 로그인 세션에서 확인한다.
public record SleepLogCreateRequestDTO(String slept_at, String woke_at) {
}
