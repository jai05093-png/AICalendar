// 파일 역할 — 회원 삭제 요청에서 받을 입력을 묶는다. Controller가 이 형식으로 받고 필요한 검사를 이어서 한다. 데이터 항목은 current_password 선언부터 읽는다.
package min.boot.aicalendar.user;
// 회원 삭제 전에 현재 비밀번호를 다시 확인하기 위한 요청이다.

public record AppUserDeleteRequestDTO(String current_password) {
}
