// 파일 역할 — 회원 조회 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 user_id, display_name 선언부터 읽는다.
package min.boot.aicalendar.user;
// 회원 조회와 친구 검색에 필요한 회원 ID와 표시 이름을 전달한다.

// 회원 조회 응답에 공개할 필드만 담는다.
public record AppUserReadResponseDTO(Long user_id, String display_name) {
}
