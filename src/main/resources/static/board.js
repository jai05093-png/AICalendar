// 파일 역할 — 모임 화면의 글·댓글·참석 관련 버튼과 입력 동작을 처리한다. 웹 화면이 서버로 요청을 보내는 부분을 확인할 수 있다.
// 게시판 목록과 상세 창, 작성·수정 폼, 상세 아래 댓글을 API에 연결한다.
const api = "/api/board/posts";
const meetingFilters = [...document.querySelectorAll("[data-meeting-filter]")];
let meetingFilter = "PUBLIC";
const list = document.querySelector("#posts");
const previous = document.querySelector("#board-prev");
const next = document.querySelector("#board-next");
const boardPage = document.querySelector("#board-page");
const boardStatus = document.querySelector("#board-status");
const newPost = document.querySelector("#new-post");
const dialog = document.querySelector("#post-dialog");
const close = document.querySelector("#close-post");
const heading = document.querySelector("#post-heading");
const detail = document.querySelector("#post-detail");
const form = document.querySelector("#post-form");
const edit = document.querySelector("#edit-post");
const remove = document.querySelector("#delete-post");
const save = form.querySelector("button");
const postStatus = document.querySelector("#post-status");
const commentList = document.querySelector("#comments-list");
const commentForm = document.querySelector("#comment-form");
const commentBody = commentForm.elements.namedItem("body");
const commentLabel = document.querySelector("#comment-label");
const saveComment = document.querySelector("#save-comment");
const cancelComment = document.querySelector("#cancel-comment");
const attendanceButtons = [...document.querySelectorAll("[data-attendance]")];
const attendanceSummary = document.querySelector("#attendance-summary");
const attendanceRoster = document.querySelector("#attendance-roster");
const attendingNames = document.querySelector("#attending-names");
const declinedNames = document.querySelector("#declined-names");
const attendanceStatus = document.querySelector("#attendance-status");
const attendanceClosed = document.querySelector("#attendance-closed");
const commentStatus = document.querySelector("#comment-status");
const timeFormatter = new Intl.DateTimeFormat("ko-KR", {
    dateStyle: "medium", timeStyle: "short", timeZone: "Asia/Seoul"
});

let page = 0;
let hasNext = false;
let busy = false;
let currentPost = null;
let editingComment = null;
let csrfToken;

async function request(url, { method = "GET", data } = {}) {
    const response = await fetch(url, {
        method,
        headers: method === "GET" ? {} : {
            "Content-Type": "application/json",
            "X-Calendar-CSRF": csrfToken
        },
        body: data ? JSON.stringify(data) : undefined
    });
    if (response.status === 401) {
        location.replace("/");
        throw new Error("다시 로그인해 주세요.");
    }
    if (!response.ok) {
        if (response.status === 403 && url.endsWith("/attendance")) throw new Error("참석 응답 권한을 확인해 주세요.");
        if (response.status === 409 && url.endsWith("/attendance")) {
            throw new Error("모집이 종료되어 참석 응답을 변경할 수 없어요.");
        }
        const commentRequest = url.includes("/comments");
        throw new Error(({
            400: "입력 내용을 확인해 주세요.",
            403: commentRequest ? "댓글 작성자만 수정하거나 삭제할 수 있어요." : "모임 작성자만 수정하거나 삭제할 수 있어요.",
            404: commentRequest ? "모임이나 댓글을 찾을 수 없어요." : "모임을 찾을 수 없어요."
        })[response.status] ?? "서버 요청을 처리하지 못했어요.");
    }
    return response.headers.get("Content-Type")?.includes("application/json") ? response.json() : null;
}

function visibilityLabel(visibility) {
    return visibility === "FRIENDS" ? "친구 공개" : "전체 공개";
}

function meetingDetails(post) {
    if (!post.meeting_start) return "일시·장소 미정";
    const start = timeFormatter.format(new Date(post.meeting_start));
    const end = timeFormatter.format(new Date(post.meeting_end));
    return start + " ~ " + end + " · " + post.meeting_place;
}

function toKoreanFormTime(value) {
    if (!value) return "";
    const timestamp = new Date(value).getTime() + 9 * 60 * 60 * 1000;
    return new Date(timestamp).toISOString().slice(0, 16);
}

const meetingDate = new Intl.DateTimeFormat("ko-KR", {
    timeZone: "Asia/Seoul", month: "long", day: "numeric", weekday: "short"
});
const meetingTime = new Intl.DateTimeFormat("ko-KR", {timeZone: "Asia/Seoul", hour: "2-digit", minute: "2-digit", hourCycle: "h23"});
const kstWeekday = new Intl.DateTimeFormat("ko-KR", {timeZone: "Asia/Seoul", weekday: "short"});
const meetingDayKey = new Intl.DateTimeFormat("sv-SE", {timeZone: "Asia/Seoul", dateStyle: "short"});

function renderList(posts) {
    list.replaceChildren();
    for (const post of posts) {
        const row = document.createElement("li");
        row.className = "meeting-row";
        const title = document.createElement("button");
        title.type = "button";
        title.className = "post-title";
        // 작성자가 입력한 제목은 HTML로 해석하지 않고 화면에 문자열로 넣는다.
        title.textContent = post.title;
        title.onclick = () => run(boardStatus, async () => showDetail(await request(api + "/" + post.post_id)));
        const details = document.createElement("p");
        details.className = "meeting-row-details";
        const start = post.meeting_start ? new Date(post.meeting_start) : null;
        const end = start ? new Date(post.meeting_end) : null;
        const date = document.createElement("span");
        date.className = "meeting-date";
        if (start && kstWeekday.format(start) === "일") date.classList.add("sunday");
        date.textContent = start ? meetingDate.format(start) : "일시 미정";
        if (start && meetingDayKey.format(start) === meetingDayKey.format(end)) {
            const hours = document.createElement("span");
            hours.className = "meeting-time";
            hours.textContent = meetingTime.formatRange(start, end);
            const venue = document.createElement("span");
            venue.className = "meeting-venue";
            venue.textContent = post.meeting_place;
            details.append(hours, venue);
        } else {
            details.textContent = meetingDetails(post);
        }
        const count = document.createElement("span");
        count.className = "meeting-count";
        count.textContent = (meetingFilter === "CLOSED" ? "모집 종료 · " : "") + "참석 " + (post.attending_count ?? 0) + "명";
        const entry = document.createElement("div");
        entry.className = "meeting-entry";
        entry.append(title, details);
        entry.append(count);
        row.append(date, entry);
        list.append(row);
    }
    if (posts.length === 0) {
        const empty = document.createElement("li");
        empty.className = "meeting-row meeting-row-details";
        empty.textContent = meetingFilter === "CLOSED" ? "종료된 모임이 없어요." : "모집 중인 모임이 없어요.";
        list.append(empty);
    }
    boardPage.textContent = (page + 1) + " 페이지";
}

// 공개 범위는 기존 API에 전달하고, 모집 종료는 종료 여부를 별도로 보낸다.
async function loadPage(target, filter = meetingFilter) {
    const params = new URLSearchParams({page: target});
    if (filter === "CLOSED") params.set("closed", "true");
    else params.set("visibility", filter);
    const result = await request(api + "?" + params);
    if (target > 0 && result.posts.length === 0) {
        await loadPage(target - 1, filter);
        return;
    }
    page = target;
    meetingFilter = filter;
    for (const button of meetingFilters) button.setAttribute("aria-pressed", String(button.dataset.meetingFilter === filter));
    hasNext = result.has_next;
    renderList(result.posts);
}

async function showDetail(post) {
    currentPost = post;
    titleAndMode(post.title, false);
    document.querySelector("#post-meta").textContent =
        post.display_name + " · " + timeFormatter.format(new Date(post.created_at)) + " · " + visibilityLabel(post.visibility)
        + (isMeetingClosed(post) ? " · 모집 종료" : "");
    document.querySelector("#meeting-details").textContent = meetingDetails(post);
    document.querySelector("#post-body").textContent = post.body;
    edit.hidden = !post.can_edit;
    remove.hidden = !post.can_edit;
    setCommentMode();
    commentList.replaceChildren();
    commentStatus.textContent = "";
    attendanceStatus.textContent = "";
    attendanceSummary.textContent = "";
    attendanceRoster.hidden = true;
    attendingNames.replaceChildren();
    declinedNames.replaceChildren();
    syncAttendanceControls();
    for (const button of attendanceButtons) button.setAttribute("aria-pressed", "false");
    try {
        renderAttendance(await request(attendanceUrl()));
    } catch (error) {
        attendanceStatus.textContent = error.message;
    }
    try {
        await loadComments();
    } catch (error) {
        commentStatus.textContent = error.message;
    }
}

// 종료 시각은 현재 화면의 모임 정보로 확인하며, 서버에서도 다시 검사한다.
function isMeetingClosed(post) {
    return Boolean(post?.meeting_end && new Date(post.meeting_end).getTime() <= Date.now());
}

function syncAttendanceControls() {
    const closed = isMeetingClosed(currentPost);
    attendanceClosed.hidden = !closed;
    for (const button of attendanceButtons) button.disabled = busy || closed;
}

// 상세 창을 열어 둔 채 종료 시간이 지나도 버튼이 잠기도록 확인한다.
setInterval(() => {
    if (dialog.open && !detail.hidden) syncAttendanceControls();
}, 1000);

function attendanceUrl() {
    return api + "/" + currentPost.post_id + "/attendance";
}

// 서버에서 받은 이름을 텍스트로 표시하고 이전 명단은 교체한다.
function renderNames(list, names) {
    list.replaceChildren();
    for (const name of names.length ? names : ["아직 응답한 회원이 없어요."]) {
        const item = document.createElement("li");
        item.textContent = name;
        list.append(item);
    }
}

function renderAttendance(result) {
    const myChoice = { ATTENDING: "참석", DECLINED: "불참" }[result.attendance] ?? "미응답";
    attendanceSummary.textContent = "참석 " + result.attending_count + "명 · 불참 " + result.declined_count + "명 · 내 응답 " + myChoice;
    renderNames(attendingNames, result.attending_names);
    renderNames(declinedNames, result.declined_names);
    attendanceRoster.hidden = false;
    for (const button of attendanceButtons) {
        button.setAttribute("aria-pressed", String(button.dataset.attendance === result.attendance));
    }
}

for (const button of attendanceButtons) {
    button.onclick = () => run(attendanceStatus, async () => {
        renderAttendance(await request(attendanceUrl(), {
            method: "PUT",
            data: { attendance: button.dataset.attendance }
        }));
        attendanceStatus.textContent = "응답을 저장했어요.";
        await loadPage(page);
    });
}

function setCommentMode(comment = null) {
    editingComment = comment?.comment_id ?? null;
    commentBody.value = comment?.body ?? "";
    commentLabel.textContent = comment ? "댓글 수정" : "댓글 쓰기";
    saveComment.textContent = comment ? "댓글 수정 저장" : "댓글 등록";
    cancelComment.hidden = comment === null;
}

function commentUrl(commentId) {
    return api + "/" + currentPost.post_id + "/comments" + (commentId == null ? "" : "/" + commentId);
}

function makeCommentButton(label, action) {
    const button = document.createElement("button");
    button.type = "button";
    button.textContent = label;
    button.disabled = busy;
    button.onclick = action;
    return button;
}

async function loadComments() {
    const comments = await request(commentUrl());
    commentList.replaceChildren();
    for (const comment of comments) {
        const row = document.createElement("li");
        row.className = "comment-row";
        const meta = document.createElement("div");
        meta.className = "comment-meta";
        meta.textContent = comment.display_name + " · " + timeFormatter.format(new Date(comment.created_at));
        const body = document.createElement("p");
        body.className = "comment-text";
        body.textContent = comment.body;
        row.append(meta, body);
        // 서버가 알려 준 권한으로 버튼을 표시한다. 실제 수정·삭제 요청에서도 서버가 권한을 확인한다.
        if (comment.can_edit) {
            const actions = document.createElement("div");
            actions.className = "comment-actions";
            actions.append(makeCommentButton("댓글 수정", () => {
                setCommentMode(comment);
                commentBody.focus();
            }), makeCommentButton("댓글 삭제", () => {
                if (!window.confirm("이 댓글을 삭제할까요?")) return;
                run(commentStatus, async () => {
                    await request(commentUrl(comment.comment_id), { method: "DELETE" });
                    if (editingComment === comment.comment_id) setCommentMode();
                    await loadComments();
                    commentStatus.textContent = "댓글을 삭제했어요.";
                });
            }));
            row.append(actions);
        }
        commentList.append(row);
    }
    if (!comments.length) {
        const empty = document.createElement("li");
        empty.className = "comment-meta";
        empty.textContent = "등록된 댓글이 없어요.";
        commentList.append(empty);
    }
}

function showForm(post = null) {
    currentPost = post;
    form.elements.namedItem("title").value = post?.title ?? "";
    form.elements.namedItem("visibility").value = post?.visibility ?? "PUBLIC";
    form.elements.namedItem("body").value = post?.body ?? "";
    form.elements.namedItem("meeting_start").value = toKoreanFormTime(post?.meeting_start);
    form.elements.namedItem("meeting_end").value = toKoreanFormTime(post?.meeting_end);
    form.elements.namedItem("meeting_place").value = post?.meeting_place ?? "";
    titleAndMode(post ? "모임 수정" : "모임 만들기", true);
    form.elements.namedItem("title").focus();
}

function titleAndMode(title, editing) {
    heading.textContent = title;
    detail.hidden = editing;
    form.hidden = !editing;
    postStatus.textContent = "";
    if (!dialog.open) dialog.showModal();
}

function syncControls() {
    for (const button of meetingFilters) button.disabled = busy;
    previous.disabled = busy || page === 0;
    next.disabled = busy || !hasNext;
    for (const button of [newPost, edit, remove, save, close]) button.disabled = busy;
    syncAttendanceControls();
    for (const button of [saveComment, cancelComment, ...commentList.querySelectorAll("button")]) button.disabled = busy;
}

async function run(status, operation) {
    if (busy) return;
    busy = true;
    status.textContent = "처리 중…";
    syncControls();
    try {
        await operation();
        if (status.textContent === "처리 중…") status.textContent = "";
    } catch (error) {
        status.textContent = error.message;
    } finally {
        busy = false;
        syncControls();
    }
}

newPost.onclick = () => showForm();
edit.onclick = () => showForm(currentPost);
close.onclick = () => dialog.close();
for (const button of meetingFilters) {
    button.onclick = () => run(boardStatus, () => loadPage(0, button.dataset.meetingFilter));
}
previous.onclick = () => run(boardStatus, () => loadPage(page - 1));
next.onclick = () => run(boardStatus, () => loadPage(page + 1));
dialog.addEventListener("cancel", (event) => { if (busy) event.preventDefault(); });

form.onsubmit = (event) => {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(form));
    if (!data.title.trim()) {
        postStatus.textContent = "모임 제목을 입력해 주세요.";
        form.elements.namedItem("title").focus();
        return;
    }
    if (!data.meeting_place.trim()) {
        postStatus.textContent = "모임 장소를 입력해 주세요.";
        form.elements.namedItem("meeting_place").focus();
        return;
    }
    if (!data.body.trim()) {
        postStatus.textContent = "모임 본문을 입력해 주세요.";
        form.elements.namedItem("body").focus();
        return;
    }
    if (data.meeting_end <= data.meeting_start) {
        postStatus.textContent = "모임 종료 시각을 시작 시각보다 늦게 지정해 주세요.";
        form.elements.namedItem("meeting_end").focus();
        return;
    }
    data.meeting_start += ":00+09:00";
    data.meeting_end += ":00+09:00";
    const postId = currentPost?.post_id;
    run(postStatus, async () => {
        const post = await request(postId ? api + "/" + postId : api, { method: postId ? "PUT" : "POST", data });
        await showDetail(post);
        await loadPage(postId ? page : 0);
        boardStatus.textContent = postId ? "모임을 수정했어요." : "모임을 등록했어요.";
    });
};

cancelComment.onclick = () => setCommentMode();
commentForm.onsubmit = (event) => {
    event.preventDefault();
    if (!commentBody.value.trim()) {
        commentStatus.textContent = "댓글 내용을 입력해 주세요.";
        commentBody.focus();
        return;
    }
    const id = editingComment;
    const body = commentBody.value;
    run(commentStatus, async () => {
        await request(commentUrl(id), { method: id === null ? "POST" : "PUT", data: {body} });
        setCommentMode();
        await loadComments();
        commentStatus.textContent = id === null ? "댓글을 등록했어요." : "댓글을 수정했어요.";
    });
};

remove.onclick = () => {
    if (!currentPost?.can_edit || !window.confirm("이 모임을 삭제할까요?")) return;
    run(postStatus, async () => {
        await request(api + "/" + currentPost.post_id, { method: "DELETE" });
        dialog.close();
        await loadPage(page);
        boardStatus.textContent = "모임을 삭제했어요.";
    });
};

run(boardStatus, async () => {
    const session = await request("/api/session");
    csrfToken = session.csrf_token;
    await loadPage(0);
});
