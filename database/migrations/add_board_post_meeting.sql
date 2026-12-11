whenever sqlerror exit sql.sqlcode

ALTER TABLE board_post ADD (
    meeting_start TIMESTAMP WITH TIME ZONE,
    meeting_end TIMESTAMP WITH TIME ZONE,
    meeting_place VARCHAR2(200 CHAR)
);

ALTER TABLE board_post ADD CONSTRAINT ck_board_post_meeting CHECK (
        (meeting_start IS NULL AND meeting_end IS NULL AND meeting_place IS NULL) OR
        (meeting_start IS NOT NULL AND meeting_end IS NOT NULL AND meeting_place IS NOT NULL
            AND meeting_end > meeting_start)
    );
