// 파일 역할 — 챗봇 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 question 선언부터 읽는다.
package min.boot.aicalendar.sleep;

public record SleepChatRequestDTO(String question) {
}
