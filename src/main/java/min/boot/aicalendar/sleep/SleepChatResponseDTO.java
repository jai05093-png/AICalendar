// 파일 역할 — 챗봇 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 answer, mode 선언부터 읽는다.
package min.boot.aicalendar.sleep;

public record SleepChatResponseDTO(String answer, String mode) {
}
