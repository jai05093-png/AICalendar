-- 파일 역할 — 모임의 공개 범위를 저장하려고 기존 글 테이블에 적용하는 변경이다.
whenever sqlerror exit sql.sqlcode

-- 이미 운영 중인 게시판에 공개 범위를 추가한다. 기존 글과 새 글의 기본값은 전체 공개다.
ALTER TABLE board_post ADD (
    visibility VARCHAR2(10 CHAR) DEFAULT 'PUBLIC' NOT NULL
        CONSTRAINT ck_board_post_visibility CHECK (visibility IN ('PUBLIC', 'FRIENDS'))
);
