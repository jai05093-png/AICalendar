// 파일 역할 — Spring Boot 프로젝트의 테스트 진입점이다. 실제 앱 코드와 테스트가 어디에 있는지 구분해서 읽는다.
package min.boot.aicalendar;
// 실제 Oracle에 연결해 서비스와 저장 동작을 검증한다. 트랜잭션 테스트의 데이터는 종료 시 롤백한다.

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import min.boot.aicalendar.event.CalendarEventRepeatRequestDTO;
import min.boot.aicalendar.event.CalendarEventRepeatRequestDTO.RepeatPattern;
import min.boot.aicalendar.event.CalendarEventService;
import min.boot.aicalendar.event.CalendarEventUpdateRequestDTO;
import min.boot.aicalendar.friendship.FriendshipService;
import min.boot.aicalendar.friendship.FriendshipUpdateRequestDTO;
import min.boot.aicalendar.post.BoardCommentRepository;
import min.boot.aicalendar.post.BoardCommentService;
import min.boot.aicalendar.post.BoardCommentWriteRequestDTO;
import min.boot.aicalendar.post.BoardPostCreateRequestDTO;
import min.boot.aicalendar.post.BoardPostService;
import min.boot.aicalendar.post.BoardPostUpdateRequestDTO;
import min.boot.aicalendar.post.MeetingAttendanceResponseDTO;
import min.boot.aicalendar.post.MeetingAttendanceService;
import min.boot.aicalendar.user.AppUserService;
import min.boot.aicalendar.user.CalendarSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class AiCalendarApplicationTests {

    @Autowired
    private AppUserService appUserService;

    @Autowired
    private CalendarEventService calendarEventService;

    @Autowired
    private FriendshipService friendshipService;

    @Autowired
    private BoardPostService boardPostService;

    @Autowired
    private BoardCommentService boardCommentService;

    @Autowired
    private BoardCommentRepository boardCommentRepository;

    @Autowired
    private MeetingAttendanceService meetingAttendanceService;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private WebApplicationContext webContext;

    @Test
    @Transactional
    void friendScheduleRequiresAcceptanceAndOnlyTheOwnerCanChangeIt() throws Exception {
        Long owner = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "작성자").getUser_id();
        Long friend = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "친구").getUser_id();
        Long stranger = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "다른 회원").getUser_id();
        var monday = LocalDate.now(java.time.ZoneId.of("Asia/Seoul"))
                .with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        var start = monday.atTime(9, 0).atOffset(ZoneOffset.ofHours(9));
        Long event = calendarEventService.createForMember(owner, new CalendarEventUpdateRequestDTO(
                "공개 일정", "내부 설명", null, start, start.plusHours(1), "FRIENDS")).getEvent_id();
        calendarEventService.createForMember(owner, new CalendarEventUpdateRequestDTO(
                "비공개 일정", null, null, start, start.plusHours(1), "PRIVATE"));
        calendarEventService.createForMember(owner, new CalendarEventUpdateRequestDTO(
                "다음 주 일정", null, null, start.plusWeeks(1), start.plusWeeks(1).plusHours(1), "FRIENDS"));
        Long relationship = friendshipService.createForMember(friend, owner).getFriendship_id();
        var mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
        var friendRequest = new MockHttpServletRequest();
        CalendarSession.open(friendRequest, friend);
        var friendSession = (MockHttpSession) friendRequest.getSession(false);
        var strangerRequest = new MockHttpServletRequest();
        CalendarSession.open(strangerRequest, stranger);
        var ownerRequest = new MockHttpServletRequest();
        CalendarSession.open(ownerRequest, owner);
        var ownerSession = (MockHttpSession) ownerRequest.getSession(false);
        String shared = "/api/calendar/events/shared/" + owner;
        mvc.perform(get(shared)).andExpect(status().isUnauthorized());
        mvc.perform(get(shared).session(friendSession)).andExpect(status().isForbidden());
        friendshipService.respondForMember(relationship, owner, new FriendshipUpdateRequestDTO("ACCEPTED"));
        mvc.perform(get(shared).session((MockHttpSession) strangerRequest.getSession(false)))
                .andExpect(status().isForbidden());
        mvc.perform(get(shared).session(friendSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.start").value(monday.toString()))
                .andExpect(jsonPath("$.events.length()").value(1))
                .andExpect(jsonPath("$.events[0].title").value("공개 일정"))
                .andExpect(jsonPath("$.events[0].description").doesNotExist());
        mvc.perform(get(shared).param("week", monday.plusWeeks(1).toString()).session(friendSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$.events[0].title").value("다음 주 일정"));
        String target = "/api/calendar/events/" + event;
        String update = """
                {"title":"수정된 공개 일정","starts_at":"%s","ends_at":"%s","visibility":"FRIENDS"}
                """.formatted(start, start.plusHours(1));
        mvc.perform(put(target).session(friendSession).header("X-Calendar-CSRF", CalendarSession.csrfToken(friendRequest))
                .contentType(MediaType.APPLICATION_JSON).content(update)).andExpect(status().isNotFound());
        mvc.perform(delete(target).session(friendSession).header("X-Calendar-CSRF", CalendarSession.csrfToken(friendRequest)))
                .andExpect(status().isNotFound());
        mvc.perform(put(target).session(ownerSession).header("X-Calendar-CSRF", CalendarSession.csrfToken(ownerRequest))
                .contentType(MediaType.APPLICATION_JSON).content(update)).andExpect(status().isOk());
        mvc.perform(delete(target).session(ownerSession).header("X-Calendar-CSRF", CalendarSession.csrfToken(ownerRequest)))
                .andExpect(status().isNoContent());
        mvc.perform(get(shared).session(friendSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.events.length()").value(0));
    }

    @Test
    @Transactional
    void sleepLogRequiresLoginAndStoresOvernightTimesForSessionMember() throws Exception {
        String email = UUID.randomUUID() + "@example.invalid";
        Long user_id = appUserService.create(email, "TestPassword!", "수면 기록 검증").getUser_id();
        var mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
        String path = "/api/calendar/sleep-logs";
        String valid = """
                {"slept_at":"2026-12-10T23:30:00+09:00","woke_at":"2026-12-11T07:00:00+09:00"}
                """;

        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(valid))
                .andExpect(status().isUnauthorized());
        var login = mvc.perform(post("/api/session").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"TestPassword!\"}"))
                .andExpect(status().isNoContent()).andReturn();
        var session = (MockHttpSession) login.getRequest().getSession(false);
        String csrf = CalendarSession.csrfToken(login.getRequest());

        mvc.perform(post(path).session(session).contentType(MediaType.APPLICATION_JSON).content(valid))
                .andExpect(status().isForbidden());
        for (String invalid : List.of(
                valid.replace("2026-12-11T07:00:00+09:00", "2026-12-10T22:00:00+09:00"),
                valid.replace("2026-12-11T07:00:00+09:00", "2026-12-10T23:30:00+09:00"),
                valid.replace("2026-12-11T07:00:00+09:00", "2026-12-11T07:00:00"),
                "{\"slept_at\":\"2026-12-10T23:30:00+09:00\"}")) {
            mvc.perform(post(path).session(session).header("X-Calendar-CSRF", csrf)
                    .contentType(MediaType.APPLICATION_JSON).content(invalid))
                    .andExpect(status().isBadRequest());
        }
        var result = mvc.perform(post(path).session(session).header("X-Calendar-CSRF", csrf)
                .contentType(MediaType.APPLICATION_JSON).content(valid))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.sleep_log_id").isNumber()).andReturn();

        // Oracle 행을 직접 읽어 세션의 회원 번호와 자정을 넘긴 두 시각을 대조한다.
        Object[] row = (Object[]) entityManager.createNativeQuery("""
                SELECT sleep_log_id, user_id,
                       TO_CHAR(slept_at AT TIME ZONE '+09:00', 'YYYY-MM-DD HH24:MI'),
                       TO_CHAR(woke_at AT TIME ZONE '+09:00', 'YYYY-MM-DD HH24:MI')
                FROM sleep_log WHERE user_id = :user_id
                """).setParameter("user_id", user_id).getSingleResult();
        assertEquals(((Number) row[0]).longValue(),
                com.jayway.jsonpath.JsonPath.<Number>read(result.getResponse().getContentAsString(),
                        "$.sleep_log_id").longValue());
        assertEquals(user_id.longValue(), ((Number) row[1]).longValue());
        assertEquals("2026-12-10 23:30", row[2]);
        assertEquals("2026-12-11 07:00", row[3]);
    }


    @Test
    @Transactional
    void meetingWebAcceptsKoreanTimeAndRequiresCsrfForAttendance() throws Exception {
        Long user = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "주최자").getUser_id();
        var request = new MockHttpServletRequest();
        CalendarSession.open(request, user);
        var session = (MockHttpSession) request.getSession(false);
        String csrf = CalendarSession.csrfToken(request);
        var mvc = MockMvcBuilders.webAppContextSetup(webContext).build();

        String route = "/api/board/posts";
        mvc.perform(post(route)
                .session(session).header("X-Calendar-CSRF", csrf).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"모임","body":"설명","visibility":"PUBLIC"}
                        """))
                .andExpect(status().isBadRequest());
        mvc.perform(post(route)
                .session(session).header("X-Calendar-CSRF", csrf).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"모임","body":"설명","visibility":"PUBLIC",
                         "meeting_start":"%s",
                         "meeting_end":"%s","meeting_place":"보드게임 카페"}
                        """.formatted(OffsetDateTime.now(ZoneOffset.ofHours(9)).withNano(0).plusDays(1),
                                OffsetDateTime.now(ZoneOffset.ofHours(9)).withNano(0).plusDays(1).plusHours(2))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.meeting_place")
                        .value("보드게임 카페"));
        Long post = boardPostService.list(user, 0).getContent().getFirst().post_id();
        String attendance = route + "/" + post + "/attendance";
        mvc.perform(put(attendance)
                .session(session).contentType(MediaType.APPLICATION_JSON).content("{\"attendance\":\"ATTENDING\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put(attendance)
                .session(session).header("X-Calendar-CSRF", csrf).contentType(MediaType.APPLICATION_JSON)
                .content("{\"attendance\":\"ATTENDING\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attending_count")
                        .value(1));
    }

    @Test
    @Transactional
    void reminderFollowsRescheduledEventAndOnceReadStaysOutOfInbox() throws Exception {
        Long owner = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "일정 작성자").getUser_id();
        Long another = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "다른 회원").getUser_id();
        var start = OffsetDateTime.now(ZoneOffset.UTC).plusHours(1).withNano(0);
        var event = calendarEventService.createForMember(owner, new CalendarEventUpdateRequestDTO(
                "알림 검증", null, null, start, start.plusHours(1), "PRIVATE"));
        var mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
        var request = new MockHttpServletRequest();
        CalendarSession.open(request, owner);
        var session = (MockHttpSession) request.getSession(false);
        var otherRequest = new MockHttpServletRequest();
        CalendarSession.open(otherRequest, another);
        var otherSession = (MockHttpSession) otherRequest.getSession(false);

        mvc.perform(post("/api/calendar/events/" + event.getEvent_id() + "/reminders").session(session)
                .header("X-Calendar-CSRF", CalendarSession.csrfToken(request))
                .contentType(MediaType.APPLICATION_JSON).content("{\"minutes_before\":10}"))
                .andExpect(status().isCreated());

        calendarEventService.updateForMember(event.getEvent_id(), owner, new CalendarEventUpdateRequestDTO(
                "알림 검증", null, null, start.plusMinutes(20), start.plusHours(1), "PRIVATE"));
        entityManager.flush();
        var reminder = entityManager.createQuery("""
                select r from EventReminder r where r.event_id = :event
                """, min.boot.aicalendar.reminder.EventReminder.class)
                .setParameter("event", event.getEvent_id()).getSingleResult();
        assertEquals(start.plusMinutes(10).toInstant(), reminder.getDue_at().toInstant());

        String readPath = "/api/calendar/reminders/" + reminder.getReminder_id() + "/read";
        mvc.perform(get("/api/calendar/reminders").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

        entityManager.createNativeQuery("""
                UPDATE event_reminder SET status = 'AVAILABLE', available_at = SYSTIMESTAMP
                WHERE reminder_id = :id
                """).setParameter("id", reminder.getReminder_id()).executeUpdate();
        entityManager.clear();

        mvc.perform(get("/api/calendar/reminders").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("알림 검증"));
        mvc.perform(get("/api/calendar/reminders").session(otherSession))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(put(readPath).session(otherSession)
                .header("X-Calendar-CSRF", CalendarSession.csrfToken(otherRequest)))
                .andExpect(status().isNotFound());
        mvc.perform(put(readPath).session(session)).andExpect(status().isForbidden());
        mvc.perform(put(readPath).session(session).header("X-Calendar-CSRF", CalendarSession.csrfToken(request)))
                .andExpect(status().isNoContent());
        var firstRead = entityManager.createQuery("select r.read_at from EventReminder r where r.reminder_id = :id",
                OffsetDateTime.class).setParameter("id", reminder.getReminder_id()).getSingleResult();
        mvc.perform(put(readPath).session(session).header("X-Calendar-CSRF", CalendarSession.csrfToken(request)))
                .andExpect(status().isNoContent());
        assertEquals(firstRead, entityManager.createQuery("select r.read_at from EventReminder r where r.reminder_id = :id",
                OffsetDateTime.class).setParameter("id", reminder.getReminder_id()).getSingleResult());
        mvc.perform(get("/api/calendar/reminders").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void contextLoads() {
    }

    @Test
    @Transactional
    // 게시글 공개 범위가 댓글에도 적용되고, 글 삭제 시 댓글이 함께 삭제되는지 확인한다.
    void commentsFollowPostVisibilityAndOnlyTheirAuthorCanChangeThem() {
        Long author = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "글 작성자")
                .getUser_id();
        Long friend = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "댓글 작성자")
                .getUser_id();
        Long outsider = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "다른 회원")
                .getUser_id();
        Long request_id = friendshipService.createForMember(author, friend).getFriendship_id();
        friendshipService.respondForMember(request_id, friend, new FriendshipUpdateRequestDTO("ACCEPTED"));

        var start = OffsetDateTime.now().withNano(0).plusDays(1);
        var input = new BoardPostCreateRequestDTO("친구 모임", "내용", "FRIENDS",
                start, start.plusHours(2), "보드게임 카페");
        Long post = boardPostService.createForMember(author, input).getPost_id();
        Long otherPost = boardPostService.createForMember(author, input).getPost_id();
        entityManager.clear();
        var meeting = boardPostService.readForMember(post, friend);
        assertEquals(start.toInstant(), meeting.getMeeting_start().toInstant());
        assertEquals(start.plusHours(2).toInstant(), meeting.getMeeting_end().toInstant());
        assertEquals("보드게임 카페", meeting.getMeeting_place());
        var listed = boardPostService.list(friend, 0).getContent().stream()
                .filter(item -> item.post_id().equals(post)).findFirst().orElseThrow();
        assertEquals("보드게임 카페", listed.meeting_place());
        Long comment = boardCommentService.create(post, friend, new BoardCommentWriteRequestDTO("첫 줄\n둘째 줄")).getComment_id();
        var visible = boardCommentService.read(post, author).getFirst();
        assertEquals("댓글 작성자", visible.display_name());
        assertEquals("첫 줄\n둘째 줄", visible.body());
        assertEquals(false, visible.can_edit());
        assertEquals(true, boardCommentService.read(post, friend).getFirst().can_edit());

        boardCommentService.update(post, comment, friend, new BoardCommentWriteRequestDTO("수정한 댓글"));
        assertEquals("수정한 댓글", boardCommentService.read(post, friend).getFirst().body());
        Long removable = boardCommentService.create(post, friend, new BoardCommentWriteRequestDTO("지울 댓글")).getComment_id();
        boardCommentService.delete(post, removable, friend);
        assertEquals(1, boardCommentService.read(post, author).size());

        boardCommentService.create(otherPost, friend, new BoardCommentWriteRequestDTO("글과 함께 삭제할 댓글"));
        boardPostService.deleteForMember(otherPost, author);
        entityManager.flush();
        assertEquals(0, boardCommentRepository.findComments(otherPost, friend).size());
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> boardCommentService.delete(post, comment, author)).getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> boardCommentService.read(post, outsider)).getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> boardCommentService.create(post, outsider, new BoardCommentWriteRequestDTO("댓글"))).getStatusCode().value());
    }

    @Test
    @Transactional
    void meetingAttendanceUsesVisibilityAndCountsEachMemberOnce() {
        Long author = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "주최자").getUser_id();
        Long friend = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "친구").getUser_id();
        Long outsider = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "다른 회원").getUser_id();
        Long friendship_id = friendshipService.createForMember(author, friend).getFriendship_id();
        OffsetDateTime start = OffsetDateTime.now().withNano(0).plusDays(1);
        Long post = boardPostService.createForMember(author, new BoardPostCreateRequestDTO(
                "친구 모임", "내용", "FRIENDS", start, start.plusHours(2), "보드게임 카페")).getPost_id();

        assertEquals(new MeetingAttendanceResponseDTO(null, 0, 0, java.util.List.of(), java.util.List.of()), meetingAttendanceService.read(post, author));
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> meetingAttendanceService.respond(post, friend, "ATTENDING")).getStatusCode().value());
        friendshipService.respondForMember(friendship_id, friend, new FriendshipUpdateRequestDTO("ACCEPTED"));
        entityManager.flush();
        assertEquals(new MeetingAttendanceResponseDTO("ATTENDING", 1, 0, java.util.List.of("친구"), java.util.List.of()),
                meetingAttendanceService.respond(post, friend, "ATTENDING"));
        assertEquals(new MeetingAttendanceResponseDTO("ATTENDING", 1, 0, java.util.List.of("친구"), java.util.List.of()),
                meetingAttendanceService.respond(post, friend, "ATTENDING"));
        assertEquals(new MeetingAttendanceResponseDTO("ATTENDING", 2, 0, java.util.List.of("주최자", "친구"), java.util.List.of()),
                meetingAttendanceService.respond(post, author, "ATTENDING"));
        assertEquals(new MeetingAttendanceResponseDTO("DECLINED", 1, 1, java.util.List.of("주최자"), java.util.List.of("친구")),
                meetingAttendanceService.respond(post, friend, "DECLINED"));
        var item = meetingAttendanceService.addCounts(boardPostService.list(author, 0).getContent()).getFirst();
        assertEquals(1L, item.attending_count());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> meetingAttendanceService.read(post, outsider)).getStatusCode().value());

        // 종료 전 응답은 남아 있고 종료 후 응답 변경은 거절되어야 한다.
        var ended = OffsetDateTime.now().withNano(0).minusHours(1);
        boardPostService.updateForMember(post, author, new BoardPostUpdateRequestDTO(
                "친구 모임", "내용", "FRIENDS", ended.minusHours(1), ended, "보드게임 카페"));
        entityManager.flush();
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> meetingAttendanceService.respond(post, author, "DECLINED")).getStatusCode().value());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> meetingAttendanceService.respond(post, friend, "ATTENDING")).getStatusCode().value());
        assertEquals(new MeetingAttendanceResponseDTO("ATTENDING", 1, 1, java.util.List.of("주최자"), java.util.List.of("친구")), meetingAttendanceService.read(post, author));
        assertEquals(new MeetingAttendanceResponseDTO("DECLINED", 1, 1, java.util.List.of("주최자"), java.util.List.of("친구")), meetingAttendanceService.read(post, friend));

        boardPostService.deleteForMember(post, author);
        entityManager.flush();
        Number remaining = (Number) entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM meeting_rsvp WHERE post_id = :post").setParameter("post", post).getSingleResult();
        assertEquals(0, remaining.intValue());
    }

    @Test
    @Transactional
    // 최신 20건이 첫 페이지에 보이고, 작성자만 수정·삭제할 수 있는지 확인한다.
    void boardListsNewestPostsAndRestrictsEditingAndDeletionToAuthors() {
        Long author = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "게시글 작성자")
                .getUser_id();
        Long reader = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "게시글 읽는 회원")
                .getUser_id();
        Long firstPost = boardPostService.createForMember(author, new BoardPostCreateRequestDTO("첫 글", "본문", null))
                .getPost_id();
        for (int index = 0; index < 19; index++) {
            boardPostService.createForMember(author, new BoardPostCreateRequestDTO("글 " + index, "본문", null));
        }
        Long latestPost = boardPostService.createForMember(author, new BoardPostCreateRequestDTO("마지막 글", "본문", null))
                .getPost_id();

        var firstPage = boardPostService.list(reader, 0);
        assertEquals(20, firstPage.getNumberOfElements());
        assertEquals(true, firstPage.hasNext());
        assertEquals(latestPost, firstPage.getContent().getFirst().post_id());
        assertEquals("게시글 작성자", firstPage.getContent().getFirst().display_name());
        assertEquals(firstPost, boardPostService.list(reader, 1).getContent().getFirst().post_id());

        boardPostService.updateForMember(latestPost, author, new BoardPostUpdateRequestDTO("수정한 글", "첫 줄\n다음 줄", null));
        assertEquals("첫 줄\n다음 줄", boardPostService.readForMember(latestPost, reader).getBody());
        boardPostService.deleteForMember(firstPost, author);
        var deleted = assertThrows(ResponseStatusException.class, () -> boardPostService.readForMember(firstPost, reader));
        assertEquals(404, deleted.getStatusCode().value());
        var editRejected = assertThrows(ResponseStatusException.class, () -> boardPostService.updateForMember(
                latestPost, reader, new BoardPostUpdateRequestDTO("다른 회원의 수정", "본문", null)));
        var deleteRejected = assertThrows(ResponseStatusException.class, () -> boardPostService.deleteForMember(latestPost, reader));
        assertEquals(403, editRejected.getStatusCode().value());
        assertEquals(403, deleteRejected.getStatusCode().value());
        assertEquals("수정한 글", boardPostService.readForMember(latestPost, reader).getTitle());
    }

    @Test
    @Transactional
    // 친구 요청 대기 상태와 수락 상태에서 목록·상세 접근 권한이 달라지는지 확인한다.
    void friendsOnlyPostsRequireAcceptedFriendshipForBothListAndDetail() {
        Long author = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "작성자")
                .getUser_id();
        Long friend = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "친구")
                .getUser_id();
        Long outsider = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "다른 회원")
                .getUser_id();
        Long request_id = friendshipService.createForMember(friend, author).getFriendship_id();
        Long publicPost = boardPostService.createForMember(author,
                new BoardPostCreateRequestDTO("전체 글", "본문", null)).getPost_id();
        Long friendsPost = boardPostService.createForMember(author,
                new BoardPostCreateRequestDTO("친구 글", "본문", "FRIENDS")).getPost_id();

        assertEquals("PUBLIC", boardPostService.readForMember(publicPost, outsider).getVisibility());
        assertEquals("FRIENDS", boardPostService.readForMember(friendsPost, author).getVisibility());
        assertEquals(false, boardPostService.list(friend, 0).getContent().stream()
                .anyMatch(item -> item.post_id().equals(friendsPost)));
        friendshipService.respondForMember(request_id, author, new FriendshipUpdateRequestDTO("ACCEPTED"));
        assertEquals("FRIENDS", boardPostService.readForMember(friendsPost, friend).getVisibility());
        assertEquals(true, boardPostService.list(friend, 0).getContent().stream()
                .anyMatch(item -> item.post_id().equals(friendsPost)));
        assertEquals(false, boardPostService.list(outsider, 0).getContent().stream()
                .anyMatch(item -> item.post_id().equals(friendsPost)));
        var hidden = assertThrows(ResponseStatusException.class, () -> boardPostService.readForMember(friendsPost, outsider));
        assertEquals(404, hidden.getStatusCode().value());
    }

    @Test
    @Transactional
    void closedMeetingsAreSeparatedAndKeepFriendVisibility() throws Exception {
        Long author = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "모임 작성자").getUser_id();
        Long friend = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "친구").getUser_id();
        Long stranger = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "다른 회원").getUser_id();
        Long relationship = friendshipService.createForMember(friend, author).getFriendship_id();
        var now = OffsetDateTime.now();
        Long open = boardPostService.createForMember(author, new BoardPostCreateRequestDTO(
                "진행 중", "내용", "PUBLIC", now.minusHours(1), now.plusHours(1), "카페")).getPost_id();
        Long pastPublic = boardPostService.createForMember(author, new BoardPostCreateRequestDTO(
                "종료 전체", "내용", "PUBLIC", now.minusHours(2), now.minusHours(1), "카페")).getPost_id();
        Long pastFriends = boardPostService.createForMember(author, new BoardPostCreateRequestDTO(
                "종료 친구", "내용", "FRIENDS", now.minusHours(2), now.minusHours(1), "카페")).getPost_id();
        assertEquals(true, boardPostService.list(stranger, 0, "PUBLIC", false).getContent().stream()
                .anyMatch(item -> item.post_id().equals(open)));
        assertEquals(false, boardPostService.list(stranger, 0, "PUBLIC", false).getContent().stream()
                .anyMatch(item -> item.post_id().equals(pastPublic)));
        assertEquals(true, boardPostService.list(stranger, 0, null, true).getContent().stream()
                .anyMatch(item -> item.post_id().equals(pastPublic)));
        assertEquals(false, boardPostService.list(friend, 0, null, true).getContent().stream()
                .anyMatch(item -> item.post_id().equals(pastFriends)));
        friendshipService.respondForMember(relationship, author, new FriendshipUpdateRequestDTO("ACCEPTED"));
        assertEquals(true, boardPostService.list(friend, 0, null, true).getContent().stream()
                .anyMatch(item -> item.post_id().equals(pastFriends)));
        assertEquals(false, boardPostService.list(stranger, 0, null, true).getContent().stream()
                .anyMatch(item -> item.post_id().equals(pastFriends)));
        assertEquals(false, boardPostService.list(friend, 0, "FRIENDS", false).getContent().stream()
                .anyMatch(item -> item.post_id().equals(pastFriends)));
        assertEquals("종료 친구", boardPostService.readForMember(pastFriends, friend).getTitle());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> boardPostService.readForMember(pastFriends, stranger)).getStatusCode().value());
        var request = new MockHttpServletRequest();
        CalendarSession.open(request, friend);
        var mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
        mvc.perform(get("/api/board/posts").param("closed", "true")
                .session((MockHttpSession) request.getSession(false)))
                .andExpect(status().isOk());
    }

    @Test
    @Transactional
    void removingAcceptedFriendRevokesAccessAndAllowsNewRequest() throws Exception {
        Long owner = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "작성자").getUser_id();
        Long friend = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "친구").getUser_id();
        Long stranger = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "다른 회원").getUser_id();
        Long relationship = friendshipService.createForMember(friend, owner).getFriendship_id();
        friendshipService.respondForMember(relationship, owner, new FriendshipUpdateRequestDTO("ACCEPTED"));
        var start = OffsetDateTime.now().withNano(0);
        Long meeting = boardPostService.createForMember(owner, new BoardPostCreateRequestDTO(
                "친구 공개 모임", "내용", "FRIENDS", start, start.plusHours(2), "카페")).getPost_id();
        calendarEventService.createForMember(owner, new CalendarEventUpdateRequestDTO(
                "친구 공개 일정", null, null, start, start.plusHours(1), "FRIENDS"));
        var mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
        var ownerRequest = new MockHttpServletRequest();
        CalendarSession.open(ownerRequest, owner);
        var ownerSession = (MockHttpSession) ownerRequest.getSession(false);
        var friendRequest = new MockHttpServletRequest();
        CalendarSession.open(friendRequest, friend);
        var friendSession = (MockHttpSession) friendRequest.getSession(false);
        var strangerRequest = new MockHttpServletRequest();
        CalendarSession.open(strangerRequest, stranger);
        var strangerSession = (MockHttpSession) strangerRequest.getSession(false);
        String removal = "/api/calendar/friends/" + relationship + "/accepted";
        String shared = "/api/calendar/events/shared/" + owner;
        String detail = "/api/board/posts/" + meeting;
        mvc.perform(get(shared).session(friendSession)).andExpect(status().isOk());
        mvc.perform(get(detail).session(friendSession)).andExpect(status().isOk());
        mvc.perform(delete(removal).session(strangerSession)
                .header("X-Calendar-CSRF", CalendarSession.csrfToken(strangerRequest))).andExpect(status().isNotFound());
        mvc.perform(delete(removal).session(ownerSession)).andExpect(status().isForbidden());
        mvc.perform(delete(removal).session(ownerSession)
                .header("X-Calendar-CSRF", CalendarSession.csrfToken(ownerRequest))).andExpect(status().isNoContent());
        entityManager.flush();
        assertEquals(0, friendshipService.readForMember(owner).size());
        assertEquals(0, friendshipService.readForMember(friend).size());
        mvc.perform(get(shared).session(friendSession)).andExpect(status().isForbidden());
        mvc.perform(get(detail).session(friendSession)).andExpect(status().isNotFound());
        assertEquals(false, boardPostService.list(friend, 0, "FRIENDS").getContent().stream()
                .anyMatch(item -> item.post_id().equals(meeting)));
        Long newRequest = friendshipService.createForMember(owner, friend).getFriendship_id();
        assertEquals("PENDING", friendshipService.readForMember(friend).getFirst().status());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> friendshipService.removeFriendForMember(newRequest, owner)).getStatusCode().value());
    }

    @Test
    @Transactional
    // 요청 방향별로 상대 이름을 반환하고, 수락·거절·취소가 목록에 반영되는지 확인한다.
    void friendsListShowsTheOtherMemberAndSupportsRespondingAndCancelling() {
        String name = "친구검색 " + UUID.randomUUID();
        Long sender = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", name + " A")
                .getUser_id();
        Long receiver = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", name + " B")
                .getUser_id();
        Long third = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "Other Friend")
                .getUser_id();

        var results = appUserService.searchMembers(sender, name);
        assertEquals(1, results.size());
        assertEquals(receiver, results.getFirst().user_id());

        Long toAccept = friendshipService.createForMember(sender, receiver).getFriendship_id();
        var incoming = friendshipService.readForMember(receiver).getFirst();
        assertEquals(true, incoming.incoming());
        assertEquals(name + " A", incoming.display_name());
        friendshipService.respondForMember(toAccept, receiver, new FriendshipUpdateRequestDTO("ACCEPTED"));
        var accepted = friendshipService.readForMember(sender).getFirst();
        assertEquals("ACCEPTED", accepted.status());
        assertEquals(name + " B", accepted.display_name());

        Long toCancel = friendshipService.createForMember(sender, third).getFriendship_id();
        friendshipService.cancelForMember(toCancel, sender);
        assertEquals(1, friendshipService.readForMember(sender).size());
        Long toReject = friendshipService.createForMember(third, sender).getFriendship_id();
        friendshipService.respondForMember(toReject, sender, new FriendshipUpdateRequestDTO("REJECTED"));
        assertEquals("REJECTED", friendshipService.readForMember(third).getFirst().status());
    }

    @Test
    @Transactional
    // 날짜를 건너뛰더라도 남은 일정의 KST 시간 범위는 유지되는지 확인한다.
    void weekdayRepeatSkipsWeekendsAndKoreanHolidaysWithoutShiftingWorkHours() {
        Long user_id = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "Repeat Test")
                .getUser_id();
        OffsetDateTime start = OffsetDateTime.parse("2026-12-24T09:00:00+09:00");
        var event = new CalendarEventUpdateRequestDTO("출근", null, null, start, start.plusHours(9), "PRIVATE");
        LocalDate lastDate = LocalDate.of(2026, 12, 28);

        int count = calendarEventService.createRecurringEvents(user_id,
                new CalendarEventRepeatRequestDTO(event, lastDate, true, null, null));
        var events = calendarEventService.readRange(user_id, start.minusHours(1), start.plusDays(5));

        assertEquals(2, count);
        assertEquals(2, events.size());
        ZoneOffset kst = ZoneOffset.ofHours(9);
        assertEquals(start, events.getFirst().getStarts_at().withOffsetSameInstant(kst));
        assertEquals(start.plusDays(4), events.getLast().getStarts_at().withOffsetSameInstant(kst));
        assertEquals(start.plusDays(4).plusHours(9), events.getLast().getEnds_at().withOffsetSameInstant(kst));
    }

    @Test
    @Transactional
    // 반복 일정이 분 단위로 저장되고 해당 날짜의 일정만 개별 수정되는지 확인한다.
    void weekdayRepeatKeepsMinutesAndEditingChangesOnlyTheSelectedOccurrence() {
        Long user_id = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "Repeat Test")
                .getUser_id();
        OffsetDateTime start = OffsetDateTime.parse("2026-12-09T09:30:00+09:00");
        OffsetDateTime end = OffsetDateTime.parse("2026-12-09T18:20:00+09:00");
        LocalDate repeatUntil = LocalDate.of(2026, 12, 24);
        var input = new CalendarEventUpdateRequestDTO("출근", null, null, start, end, "PRIVATE");
        assertEquals(12, calendarEventService.createRecurringEvents(
                user_id, new CalendarEventRepeatRequestDTO(input, repeatUntil, true, RepeatPattern.WEEKDAYS, null)));

        var before = calendarEventService.readRange(user_id, start.minusHours(1), start.plusDays(16));
        var selected = before.getFirst();
        calendarEventService.updateForMember(selected.getEvent_id(), user_id,
                new CalendarEventUpdateRequestDTO("출근", null, null, start.plusMinutes(15), end, "PRIVATE"));

        var after = calendarEventService.readRange(user_id, start.minusHours(1), start.plusDays(16));
        assertEquals(12, after.size());
        ZoneOffset kst = ZoneOffset.ofHours(9);
        assertEquals(start.plusMinutes(15), after.getFirst().getStarts_at().withOffsetSameInstant(kst));
        for (var event : after.subList(1, after.size())) {
            assertEquals(start.toLocalTime(), event.getStarts_at().withOffsetSameInstant(kst).toLocalTime());
            assertEquals(end.toLocalTime(), event.getEnds_at().withOffsetSameInstant(kst).toLocalTime());
        }
        assertEquals(repeatUntil, after.getLast().getStarts_at().withOffsetSameInstant(kst).toLocalDate());
    }

    @Test
    @Transactional
    // 매일 반복의 주말 포함 기본값과 공휴일 제외 옵션을 검증한다.
    void dailyRepeatIncludesWeekendsAndCanSkipHolidays() {
        Long user_id = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "Repeat Test")
                .getUser_id();
        OffsetDateTime start = OffsetDateTime.parse("2026-12-24T09:30:00+09:00");
        LocalDate repeatUntil = LocalDate.of(2026, 12, 28);
        var daily = new CalendarEventUpdateRequestDTO("운동", null, null, start, start.plusHours(1), "PRIVATE");
        var skip = new CalendarEventUpdateRequestDTO("공휴일 제외 운동", null, null, start, start.plusHours(1), "PRIVATE");
        assertEquals(5, calendarEventService.createRecurringEvents(user_id,
                new CalendarEventRepeatRequestDTO(daily, repeatUntil, null, RepeatPattern.DAILY, null)));
        assertEquals(4, calendarEventService.createRecurringEvents(user_id,
                new CalendarEventRepeatRequestDTO(skip, repeatUntil, true, RepeatPattern.DAILY, null)));

        ZoneOffset kst = ZoneOffset.ofHours(9);
        var dates = calendarEventService.readRange(user_id, start, start.plusDays(5)).stream()
                .filter(event -> event.getTitle().equals(skip.title()))
                .map(event -> event.getStarts_at().withOffsetSameInstant(kst).toLocalDate())
                .toList();
        assertEquals(List.of(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 26),
                LocalDate.of(2026, 12, 27), repeatUntil), dates);
    }

    @Test
    @Transactional
    // 직접 선택한 요일만 저장되고 공휴일 제외 규칙도 함께 적용되는지 확인한다.
    void customRepeatCreatesOnlySelectedDaysAndCanSkipHolidays() {
        Long user_id = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "Repeat Test")
                .getUser_id();
        OffsetDateTime start = OffsetDateTime.parse("2026-12-21T09:30:00+09:00");
        LocalDate lastDate = LocalDate.of(2026, 12, 28);
        var input = new CalendarEventUpdateRequestDTO("학원", null, null, start, start.plusHours(1), "PRIVATE");
        var chosenDays = Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY);
        assertEquals(4, calendarEventService.createRecurringEvents(user_id,
                new CalendarEventRepeatRequestDTO(input, lastDate, false, RepeatPattern.CUSTOM, chosenDays)));
        assertEquals(0, calendarEventService.readRange(user_id, start.plusDays(1), start.plusDays(2)).size());
        var dates = calendarEventService.readRange(user_id, start, start.plusDays(8)).stream()
                .map(event -> event.getStarts_at().withOffsetSameInstant(ZoneOffset.ofHours(9)).toLocalDate()).toList();
        assertEquals(List.of(start.toLocalDate(), start.plusDays(2).toLocalDate(), start.plusDays(3).toLocalDate(),
                lastDate), dates);

        assertEquals(0, calendarEventService.readRange(user_id, start.plusDays(4), start.plusDays(5)).size());
        var excludeChristmas = assertThrows(ResponseStatusException.class, () -> calendarEventService.createRecurringEvents(
                user_id, new CalendarEventRepeatRequestDTO(input, LocalDate.of(2026, 12, 25),
                        true, RepeatPattern.CUSTOM, Set.of(DayOfWeek.FRIDAY))));
        assertEquals(400, excludeChristmas.getStatusCode().value());
    }

    @Test
    @Transactional
    // 내 일정과 다른 회원 일정이 섞이면 어느 일정도 삭제하지 않아야 한다.
    void bulkDeleteRemovesSelectedEventsAndRejectsMixedOwnershipWithoutPartialDeletion() {
        Long owner_id = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "Owner")
                .getUser_id();
        Long other_id = appUserService.create(UUID.randomUUID() + "@example.invalid", "TestPassword!", "Other")
                .getUser_id();
        OffsetDateTime start = OffsetDateTime.parse("2026-12-09T09:30:00+09:00");
        var input = new CalendarEventUpdateRequestDTO("출근", null, null, start, start.plusHours(1), "PRIVATE");
        Long first = calendarEventService.createForMember(owner_id, input).getEvent_id();
        Long second = calendarEventService.createForMember(owner_id, input).getEvent_id();
        Long retained = calendarEventService.createForMember(owner_id, input).getEvent_id();
        Long foreign = calendarEventService.createForMember(other_id, input).getEvent_id();

        assertEquals(2, calendarEventService.deleteSelectedForMember(owner_id, List.of(first, second, first)));
        var rejected = assertThrows(ResponseStatusException.class,
                () -> calendarEventService.deleteSelectedForMember(owner_id, List.of(retained, foreign)));
        assertEquals(404, rejected.getStatusCode().value());
        var own = calendarEventService.readRange(owner_id, start.minusHours(1), start.plusDays(2));
        var other = calendarEventService.readRange(other_id, start.minusHours(1), start.plusDays(2));
        assertEquals(1, own.size());
        assertEquals(retained, own.getFirst().getEvent_id());
        assertEquals(1, other.size());
        assertEquals(foreign, other.getFirst().getEvent_id());
    }
}
