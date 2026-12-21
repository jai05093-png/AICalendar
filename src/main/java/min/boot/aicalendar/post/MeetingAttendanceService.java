// 파일 역할 — 모임 참석 여부에 적용할 업무 규칙을 담는다. Controller가 넘긴 요청을 검토하고 저장·조회가 필요하면 Repository를 호출한다.
package min.boot.aicalendar.post;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MeetingAttendanceService {

    private final BoardPostService boardPostService;
    private final JdbcClient jdbc;

    public MeetingAttendanceService(BoardPostService boardPostService, JdbcClient jdbc) {
        this.boardPostService = boardPostService;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public MeetingAttendanceResponseDTO read(Long post_id, Long user_id) {
        boardPostService.readForMember(post_id, user_id);
        return summarize(post_id, user_id);
    }

    @Transactional
    public MeetingAttendanceResponseDTO respond(Long post_id, Long user_id, String attendance) {
        boardPostService.readForMember(post_id, user_id);
        if (!"ATTENDING".equals(attendance) && !"DECLINED".equals(attendance)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "참석 또는 불참을 선택해 주세요.");
        }

        // 같은 모임의 응답 변경을 순서대로 처리해 동시에 등록해도 응답이 중복되지 않게 한다.
        jdbc.sql("SELECT post_id FROM board_post WHERE post_id = ? FOR UPDATE")
                .param(post_id).query(Long.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "모임을 찾을 수 없습니다."));
        boardPostService.readForMember(post_id, user_id);
        // 모임 행 잠금을 얻은 뒤 DB 시각으로 종료 여부를 확인한다.
        // 대기 중 종료되거나 다른 요청이 종료 시각을 바꾼 경우에도 변경을 거절한다.
        long closed = jdbc.sql("SELECT COUNT(*) FROM board_post WHERE post_id = ? AND meeting_end <= SYSTIMESTAMP")
                .param(post_id).query(Long.class).single();
        if (closed > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "모집이 종료된 모임은 참석 응답을 변경할 수 없습니다.");
        }
        int updated = jdbc.sql("UPDATE meeting_rsvp SET attendance = ? WHERE post_id = ? AND user_id = ?")
                .params(attendance, post_id, user_id).update();
        if (updated == 0) {
            jdbc.sql("INSERT INTO meeting_rsvp (post_id, user_id, attendance) VALUES (?, ?, ?)")
                    .params(post_id, user_id, attendance).update();
        }
        return summarize(post_id, user_id);
    }

    @Transactional(readOnly = true)
    public List<BoardPostListItemDTO> addCounts(List<BoardPostListItemDTO> visiblePosts) {
        if (visiblePosts.isEmpty()) return visiblePosts;
        Map<Long, Long> counts = new HashMap<>();
        jdbc.sql("""
                SELECT post_id, COUNT(*) AS attending_count FROM meeting_rsvp
                WHERE attendance = 'ATTENDING' AND post_id IN (:post_ids)
                GROUP BY post_id
                """).param("post_ids", visiblePosts.stream().map(BoardPostListItemDTO::post_id).toList())
                .query((rs, row) -> Map.entry(rs.getLong("post_id"), rs.getLong("attending_count")))
                .list().forEach(entry -> counts.put(entry.getKey(), entry.getValue()));
        return visiblePosts.stream().map(post -> post.withAttendingCount(counts.getOrDefault(post.post_id(), 0L))).toList();
    }

    private MeetingAttendanceResponseDTO summarize(Long post_id, Long user_id) {
        // 응답과 회원 이름을 한 번에 조회하고 명단의 크기로 인원을 계산한다.
        List<AttendanceMember> members = jdbc.sql("""
                SELECT r.user_id, u.display_name, r.attendance
                FROM meeting_rsvp r JOIN app_user u ON u.user_id = r.user_id
                WHERE r.post_id = ?
                ORDER BY u.display_name, r.user_id
                """).param(post_id)
                .query((rs, row) -> new AttendanceMember(rs.getLong("user_id"),
                        rs.getString("display_name"), rs.getString("attendance")))
                .list();
        List<String> attending_names = new ArrayList<>();
        List<String> declined_names = new ArrayList<>();
        String attendance = null;
        for (AttendanceMember member : members) {
            if (member.user_id().equals(user_id)) attendance = member.attendance();
            if ("ATTENDING".equals(member.attendance())) attending_names.add(member.display_name());
            if ("DECLINED".equals(member.attendance())) declined_names.add(member.display_name());
        }
        return new MeetingAttendanceResponseDTO(attendance, attending_names.size(), declined_names.size(),
                attending_names, declined_names);
    }

    private record AttendanceMember(Long user_id, String display_name, String attendance) {
    }
}
