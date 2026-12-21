-- 파일 역할 — 기존 모임 기능에서 회원별 참석 응답을 기록할 구조를 추가한다.
whenever sqlerror exit sql.sqlcode

-- 각 회원은 모임마다 한 가지 응답만 저장한다.
CREATE TABLE meeting_rsvp (
    post_id NUMBER(19) NOT NULL,
    user_id NUMBER(19) NOT NULL,
    attendance VARCHAR2(10 CHAR) NOT NULL,
    CONSTRAINT pk_meeting_rsvp PRIMARY KEY (post_id, user_id),
    CONSTRAINT fk_meeting_rsvp_post FOREIGN KEY (post_id) REFERENCES board_post (post_id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_rsvp_user FOREIGN KEY (user_id) REFERENCES app_user (user_id) ON DELETE CASCADE,
    CONSTRAINT ck_meeting_rsvp_status CHECK (attendance IN ('ATTENDING', 'DECLINED'))
);

CREATE INDEX ix_meeting_rsvp_user ON meeting_rsvp (user_id);
