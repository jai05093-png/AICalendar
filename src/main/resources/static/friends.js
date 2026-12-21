// 파일 역할 — 친구 화면에서 목록과 친구 요청을 처리한다. 공개 일정 조회로 넘어가는 동작도 서버의 친구·일정 권한 확인과 함께 읽는다.
// 기존 달력의 친구 창에서 회원 검색, 친구 관계 목록, 요청 버튼을 연결한다.
const endpoint = "/api/calendar/friends";
const dialog = document.querySelector("#friends-dialog");
const searchForm = document.querySelector("#friend-search");
const closeButton = document.querySelector("#close-friends");
const status = document.querySelector("#friends-status");
const searchList = document.querySelector("#friend-search-results");
const acceptedList = document.querySelector("#accepted-friends");
const receivedList = document.querySelector("#received-friends");
const sentList = document.querySelector("#sent-friends");
const names = {PENDING: "대기 중", ACCEPTED: "친구", REJECTED: "거절됨"};

let relationships = [];
let searchResults = null;
let csrfToken;
let busy = false;

async function request(url, options) {
    const response = await fetch(url, options);
    if (response.status === 401) {
        location.replace("/");
        throw new Error("다시 로그인해 주세요.");
    }
    if (!response.ok) {
        const messages = {
            400: "입력값을 확인해 주세요.",
            403: "이 요청을 처리할 권한이 없어요.",
            404: "회원이나 친구 요청을 찾을 수 없어요.",
            409: "이미 요청했거나 처리된 친구 관계예요."
        };
        throw new Error(messages[response.status] ?? "친구 요청을 처리하지 못했어요.");
    }
    return response.status === 204 || response.status === 201 ? null : response.json();
}

function item(tag, text, className) {
    const element = document.createElement(tag);
    element.textContent = text;
    if (className) element.className = className;
    return element;
}

function action(label, handler, className) {
    const button = item("button", label, className);
    button.type = "button";
    button.disabled = busy;
    button.onclick = handler;
    return button;
}

function row(member, subtitle, actions = []) {
    const entry = item("li", "", "friend-row");
    const identity = item("div", "", "friend-identity");
    identity.append(item("strong", member.display_name), item("span", subtitle));
    entry.append(identity);
    if (actions.length) {
        const group = item("div", "", "friend-actions");
        group.append(...actions);
        entry.append(group);
    }
    return entry;
}

function showList(target, entries, emptyText) {
    target.replaceChildren(...(entries.length ? entries : [item("li", emptyText, "friend-empty")]));
}

function respond(friendship, newStatus) {
    const message = newStatus === "ACCEPTED" ? "친구 요청을 수락했어요." : "친구 요청을 거절했어요.";
    return mutate(endpoint + "/" + friendship.friendship_id, "PATCH", {status: newStatus}, message);
}

function removeFriend(friendship) {
    if (!window.confirm(friendship.display_name + "님을 친구 목록에서 삭제할까요?")) return;
    return mutate(endpoint + "/" + friendship.friendship_id + "/accepted", "DELETE", null, "친구를 삭제했어요.");
}

function render() {
    // 같은 친구 관계 응답을 상태와 요청 방향으로 나누어 세 목록을 만든다.
    showList(acceptedList, relationships.filter((entry) => entry.status === "ACCEPTED")
        .map((entry) => row(entry, "회원 ID " + entry.user_id, [
            action("공개 일정 보기", () => showFriendSchedule(entry)),
            action("친구 삭제", () => removeFriend(entry), "danger")
        ])), "아직 추가된 친구가 없어요.");
    showList(receivedList, relationships.filter((entry) => entry.incoming && entry.status !== "ACCEPTED")
        .map((entry) => row(entry, names[entry.status], entry.status === "PENDING" ? [
            action("수락", () => respond(entry, "ACCEPTED")),
            action("거절", () => respond(entry, "REJECTED"))
        ] : [])), "받은 요청이 없어요.");
    showList(sentList, relationships.filter((entry) => !entry.incoming && entry.status !== "ACCEPTED")
        .map((entry) => row(entry, names[entry.status], entry.status === "PENDING" ? [
            action("취소", () => mutate(endpoint + "/" + entry.friendship_id, "DELETE", null, "요청을 취소했어요."))
        ] : [])), "보낸 요청이 없어요.");

    if (searchResults === null) {
        searchList.replaceChildren();
        return;
    }
    const relationshipsByMember = new Map(relationships.map((entry) => [entry.user_id, entry.status]));
    showList(searchList, searchResults.map((member) => {
        const existingStatus = relationshipsByMember.get(member.user_id);
        return row(member, "회원 ID " + member.user_id + (existingStatus ? " · " + names[existingStatus] : ""),
            existingStatus ? [] : [action("요청 보내기", () =>
                mutate(endpoint, "POST", {addressee_id: member.user_id}, "친구 요청을 보냈어요."))]);
    }), "해당 이름의 회원을 찾지 못했어요.");
}

async function run(operation) {
    if (busy) return;
    busy = true;
    searchForm.querySelector("button").disabled = true;
    status.textContent = "처리 중…";
    render();
    try {
        await operation();
    } catch (error) {
        status.textContent = error.message;
    } finally {
        busy = false;
        searchForm.querySelector("button").disabled = false;
        render();
    }
}

function mutate(url, method, data, message) {
    return run(async () => {
        await request(url, {
            method,
            headers: {"Content-Type": "application/json", "X-Calendar-CSRF": csrfToken},
            body: data ? JSON.stringify(data) : undefined
        });
        // 요청 결과를 화면에서 추정하지 않고 서버가 저장한 최신 상태를 다시 불러온다.
        relationships = await request(endpoint);
        status.textContent = message;
    });
}

document.querySelector("#open-friends").onclick = () => {
    dialog.showModal();
    run(async () => {
        const [session, list] = await Promise.all([request("/api/session"), request(endpoint)]);
        csrfToken = session.csrf_token;
        relationships = list;
        status.textContent = "";
    });
};
closeButton.onclick = () => dialog.close();
searchForm.onsubmit = (event) => {
    event.preventDefault();
    const name = searchForm.elements.namedItem("name").value.trim();
    if (!name) {
        status.textContent = "검색할 이름을 입력해 주세요.";
        searchForm.elements.namedItem("name").focus();
        return;
    }
    run(async () => {
        searchResults = await request(endpoint + "/members?" + new URLSearchParams({name}));
        status.textContent = "";
    });
};

const scheduleDialog = document.querySelector("#friend-schedule");
const scheduleWeek = document.querySelector("#friend-schedule-week");
const scheduleStatus = document.querySelector("#friend-schedule-status");
const scheduleEvents = document.querySelector("#friend-schedule-events");
const schedulePrev = document.querySelector("#friend-schedule-prev");
const scheduleNext = document.querySelector("#friend-schedule-next");
const scheduleTime = new Intl.DateTimeFormat("ko-KR", {
    dateStyle: "short", timeStyle: "short", timeZone: "Asia/Seoul"
});
let scheduleRequest;
let scheduleMonday;
let scheduleFriend;

function showFriendSchedule(friend) {
    scheduleFriend = friend;
    document.querySelector("#friend-schedule-title").textContent = friend.display_name + "님의 공개 일정";
    scheduleDialog.showModal();
    loadFriendSchedule();
}

async function loadFriendSchedule(week) {
    scheduleRequest?.abort();
    const controller = new AbortController();
    scheduleRequest = controller;
    schedulePrev.disabled = scheduleNext.disabled = true;
    scheduleEvents.replaceChildren();
    scheduleWeek.textContent = "";
    scheduleStatus.textContent = "공개 일정을 불러오는 중이에요.";
    const query = week ? "?" + new URLSearchParams({week}) : "";
    try {
        const data = await request("/api/calendar/events/shared/" + scheduleFriend.user_id + query,
            {signal: controller.signal});
        if (controller.signal.aborted) return;
        scheduleMonday = data.start;
        scheduleWeek.textContent = data.start + " ~ " + data.end + " (한국 시간)";
        showList(scheduleEvents, data.events.map(event => row(
            {display_name: event.title},
            scheduleTime.format(new Date(event.starts_at)) + " ~ " + scheduleTime.format(new Date(event.ends_at))
        )), "이 주에 공개된 일정이 없어요.");
        scheduleStatus.textContent = "";
        schedulePrev.disabled = scheduleNext.disabled = false;
    } catch (error) {
        if (!controller.signal.aborted) scheduleStatus.textContent = error.message;
    }
}

function moveFriendSchedule(days) {
    const date = new Date(scheduleMonday + "T00:00:00Z");
    date.setUTCDate(date.getUTCDate() + days);
    loadFriendSchedule(date.toISOString().slice(0, 10));
}

schedulePrev.onclick = () => moveFriendSchedule(-7);
scheduleNext.onclick = () => moveFriendSchedule(7);
document.querySelector("#friend-schedule-close").onclick = () => scheduleDialog.close();
scheduleDialog.addEventListener("close", () => {
    if (!scheduleDialog.open) scheduleRequest?.abort();
});

if (new URLSearchParams(location.search).has("friends")) {
    document.querySelector("#open-friends").click();
}
