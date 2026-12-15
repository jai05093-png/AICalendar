// 파일 역할 — 모임 댓글 작성·수정 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 body 선언부터 읽는다.
package min.boot.aicalendar.post;
// 댓글 등록과 수정 폼에서 공통으로 사용하는 본문 입력값이다.

public record BoardCommentWriteRequestDTO(String body) {
}
