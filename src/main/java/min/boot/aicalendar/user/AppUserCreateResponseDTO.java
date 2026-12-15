// 파일 역할 — 회원 등록 결과를 호출한 화면이나 API에 전달할 때 쓰는 자료 형식이다. 데이터 항목은 user_id, email, display_name, created_at 선언부터 읽는다.
package min.boot.aicalendar.user;
// 생성된 계정의 식별자와 등록 정보를 반환한다. 비밀번호 해시는 엔티티 내부에 둔다.

import java.time.OffsetDateTime;

// 등록 결과를 반환하며 비밀번호와 해시는 포함하지 않는다.
public record AppUserCreateResponseDTO(Long user_id, String email, String display_name, OffsetDateTime created_at) {
}
