// 파일 역할 — 회원 수정 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 user_id, display_name 선언부터 읽는다.
package min.boot.aicalendar.user;
// 수정이 끝난 회원의 ID와 표시 이름을 반환한다.

public record AppUserUpdateResponseDTO(Long user_id, String display_name) {
}
