// 파일 역할 — 기존 웹 달력의 일정 표시와 일정 입력·관리 동작을 담당한다. calendar.html의 폼과 버튼을 찾아 보면 흐름이 이어진다.
// 기존 웹 달력의 날짜 이동, 일정 폼, 반복 등록, 일정 관리를 처리한다.
"use strict";

const calendar = document.querySelector("#calendar");
const period = document.querySelector("#period");
let calendarView = new URLSearchParams(location.search).get("view") === "month" ? "month" : "week";
const viewButtons = [...document.querySelectorAll("[data-calendar-view]")];
const status = document.querySelector("#calendar-status");
const editor = document.querySelector("#editor");
const editorHeading = document.querySelector("#editor-heading");
const detail = document.querySelector("#event-detail");
const editButton = document.querySelector("#edit-event");
const form = document.querySelector("#event-form");
const editorStatus = document.querySelector("#editor-status");
const save = document.querySelector("#save");
const remove = document.querySelector("#remove");
const picker = document.querySelector("#date-picker");
const pickerGrid = document.querySelector("#picker-grid");
const repeatOptions = document.querySelector("#repeat-options");
const repeatDetails = document.querySelector("#repeat-details");
const repeatDays = document.querySelector("#repeat-days");
const api = "/api/calendar/events";
const dayMs = 86_400_000;
const kstMs = 9 * 3_600_000;
const weekdays = ["월", "화", "수", "목", "금", "토", "일"];
const kzDate = (value) => new Date(new Date(value).getTime() + kstMs);
const asDate = (date) => date.toISOString().slice(0, 10);
const asInput = (date) => date.toISOString().slice(0, 16);
const stepDays = (date, days) => new Date(date.getTime() + days * dayMs);
const startOfDay = (date) => new Date(asDate(date) + "T00:00:00Z");
const monday = (date) => stepDays(date, -((date.getUTCDay() + 6) % 7));
const time = (date) => date.toISOString().slice(11, 16);
const localTimestamp = (date) => asInput(date) + ":00+09:00";
const field = (name) => form.elements.namedItem(name);

let anchor = startOfDay(kzDate(Date.now()));
let events = [];
let holidays = {};
let editingId = null;
let csrfToken;
let requestNumber = 0;
const chosenDates = {};
let pickerTarget = null;
let pickerMonth;

function layout() {
    if (calendarView === "week") {
        const start = monday(anchor);
        return {start, end: stepDays(start, 7)};
    }
    const first = new Date(Date.UTC(anchor.getUTCFullYear(), anchor.getUTCMonth(), 1));
    const start = monday(first);
    const next = new Date(Date.UTC(anchor.getUTCFullYear(), anchor.getUTCMonth() + 1, 1));
    const days = Math.ceil((next - start) / dayMs / 7) * 7;
    return {start, end: stepDays(start, days)};
}

async function request(url, options) {
    const response = await fetch(url, options);
    if (response.status === 401) {
        location.replace("/");
        throw new Error("다시 로그인해 주세요.");
    }
    if (!response.ok) {
        const message = {
            400: "제목과 날짜·시간을 확인해 주세요.",
            403: "요청 권한을 확인해 주세요.",
            404: "이 일정을 찾을 수 없어요.",
            409: "다른 요청과 충돌했어요. 다시 확인해 주세요."
        };
        throw new Error(message[response.status] ?? "서버 요청을 처리하지 못했어요.");
    }
    return response.status === 204 ? null : response.json();
}

async function loadEvents() {
    // 날짜 이동이 빠르게 이어질 때 마지막 요청의 응답만 달력에 반영한다.
    const sequence = ++requestNumber;
    const {start, end} = layout();
    const query = new URLSearchParams({start: localTimestamp(start), end: localTimestamp(end)});
    status.textContent = "일정을 불러오는 중…";
    try {
        const data = await request(api + "?" + query);
        if (sequence !== requestNumber) return;
        events = data;
        status.textContent = "";
    } catch (error) {
        if (sequence !== requestNumber) return;
        events = [];
        status.textContent = error.message;
    }
    render();
}

function element(tag, className, text) {
    const item = document.createElement(tag);
    if (className) item.className = className;
    if (text) item.textContent = text;
    return item;
}

function button(className, text, action, label) {
    const item = element("button", className, text);
    item.type = "button";
    item.onclick = action;
    if (label) item.setAttribute("aria-label", label);
    return item;
}

function eventsForDay(date) {
    const end = stepDays(date, 1);
    return events.flatMap((event) => {
        const starts = kzDate(event.starts_at);
        const ends = kzDate(event.ends_at);
        if (starts >= end || ends <= date) return [];
        return [{
            event,
            startMinute: Math.max(0, (starts - date) / 60_000),
            endMinute: Math.min(1440, (ends - date) / 60_000)
        }];
    }).sort((left, right) => left.startMinute - right.startMinute);
}

function appendHoliday(parent, date) {
    const holiday = holidays[asDate(date)];
    if (holiday) parent.append(element("span", "holiday-name", holiday));
}

const calendarScroll = document.querySelector("#calendar-scroll");
let lastCalendarView;
const periodDate = new Intl.DateTimeFormat("ko-KR", {month: "long", day: "numeric", timeZone: "UTC"});

function render() {
    const {start, end} = layout();
    const today = asDate(kzDate(Date.now()));
    calendar.replaceChildren();
    if (calendarView === "week") {
        period.textContent = start.getUTCFullYear() + "년 " + periodDate.formatRange(start, stepDays(end, -1));
        renderWeek(start, today);
    } else {
        period.textContent = anchor.getUTCFullYear() + "년 " + (anchor.getUTCMonth() + 1) + "월";
        renderMonth(start, end, today);
    }
    calendarScroll.classList.toggle("paper-week", calendarView === "week");
    if (lastCalendarView !== calendarView) {
        calendarScroll.scrollTop = calendarView === "week" ? 9 * calendar.querySelector(".hour-label").offsetHeight : 0;
        lastCalendarView = calendarView;
    }
}

function renderWeek(start, today) {
    const headings = element("div", "week-head");
    const body = element("div", "week-body");
    const hours = element("div");
    headings.append(element("div", "", "KST"));
    body.append(hours);
    for (let hour = 0; hour < 24; hour++) {
        hours.append(element("span", "hour-label", String(hour).padStart(2, "0") + ":00"));
    }
    weekdays.forEach((day, index) => {
        const date = stepDays(start, index);
        const dateLabel = asDate(date);
        const heading = element("div", dateLabel === today ? "today" : "");
        heading.classList.toggle("weekend", index === 6);
        heading.append(element("strong", "", day), element("span", "week-date", periodDate.format(date)));
        if (dateLabel === today) heading.setAttribute("aria-current", "date");
        heading.classList.toggle("holiday", Boolean(holidays[dateLabel]));
        appendHoliday(heading, date);
        headings.append(heading);
        const column = element("div", "day-column");
        for (let hour = 0; hour < 24; hour++) {
            const startTime = new Date(date.getTime() + hour * 3_600_000);
            column.append(button("slot", "", () => openEditor(startTime),
                dateLabel + " " + time(startTime) + " 일정 추가"));
        }
        const items = eventsForDay(date);
        const laneEnds = [];
        for (const item of items) {
            const freeLane = laneEnds.findIndex((endMinute) => endMinute <= item.startMinute);
            item.lane = freeLane === -1 ? laneEnds.length : freeLane;
            laneEnds[item.lane] = item.endMinute;
        }
        const laneWidth = 100 / Math.max(1, laneEnds.length);
        for (const item of items) {
            const timeLabel = time(kzDate(item.event.starts_at)) + "–" + time(kzDate(item.event.ends_at));
            const entry = button("week-event", "", () => openDetail(item.event), item.event.title + " " + timeLabel);
            if (item.event.category) entry.dataset.category = item.event.category;
            entry.append(element("strong", "", item.event.title));
            if (item.endMinute - item.startMinute >= 45) entry.append(element("span", "event-time", timeLabel));
            entry.style.top = (item.startMinute / 1440 * 100) + "%";
            entry.style.height = (Math.max(15, item.endMinute - item.startMinute) / 1440 * 100) + "%";
            entry.style.insetInlineStart = (laneWidth * item.lane) + "%";
            entry.style.width = laneWidth + "%";
            column.append(entry);
        }
        body.append(column);
    });
    calendar.append(headings, body);
}

function renderMonth(start, end, today) {
    const grid = element("div", "month-grid");
    weekdays.forEach((day) => grid.append(element("div", "month-head", day)));
    for (let date = start; date < end; date = stepDays(date, 1)) {
        const cell = element("div", "month-cell" + (date.getUTCMonth() === anchor.getUTCMonth() ? "" : " outside"));
        const addAt = new Date(date.getTime() + 9 * 3_600_000);
        const dayNumber = button(asDate(date) === today ? "day-number today" : "day-number",
            String(date.getUTCDate()), () => openEditor(addAt), asDate(date) + " 일정 추가");
        dayNumber.classList.toggle("holiday", Boolean(holidays[asDate(date)]));
        cell.append(dayNumber);
        appendHoliday(cell, date);
        for (const {event} of eventsForDay(date)) {
            cell.append(button("month-event", event.title, () => openDetail(event)));
        }
        grid.append(cell);
    }
    calendar.append(grid);
}

function openDetail(event) {
    form.hidden = true;
    detail.hidden = false;
    editorHeading.textContent = "일정 상세";
    const values = {
        title: event.title,
        start: asInput(kzDate(event.starts_at)).replace("T", " "),
        end: asInput(kzDate(event.ends_at)).replace("T", " "),
        visibility: event.visibility === "FRIENDS" ? "친구 공개" : "비공개",
        category: event.category,
        description: event.description
    };
    for (const [name, value] of Object.entries(values)) {
        document.querySelector("#detail-" + name).textContent = value || "—";
    }
    setupReminderReservation(event);
    editButton.onclick = () => openEditor(null, event);
    editor.showModal();
    editButton.focus();
}

function setupReminderReservation(event) {
    const button = document.querySelector("#reserve-reminder");
    const input = document.querySelector("#reminder-minutes");
    const message = document.querySelector("#reserve-reminder-status");
    input.value = "10";
    message.textContent = "";
    const alreadyStarted = () => new Date(event.starts_at).getTime() <= Date.now();
    button.disabled = alreadyStarted();
    button.onclick = async () => {
        if (!input.reportValidity()) {
            message.textContent = "알림 간격을 0~999999999분 사이의 정수로 입력해 주세요.";
            return;
        }
        button.disabled = true;
        try {
            const response = await fetch(api + "/" + event.event_id + "/reminders", {
                method: "POST",
                headers: {"Content-Type": "application/json", "X-Calendar-CSRF": csrfToken},
                body: JSON.stringify({minutes_before: Number(input.value)})
            });
            if (response.status === 401) {
                location.replace("/");
                return;
            }
            message.textContent = response.ok ? "알림을 예약했어요."
                : response.status === 409 ? "같은 간격의 알림이 이미 있어요."
                : "시작 시각과 알림 간격을 확인해 주세요.";
        } catch {
            message.textContent = "알림을 저장하지 못했어요. 다시 시도해 주세요.";
        } finally {
            button.disabled = alreadyStarted();
        }
    };
}

function openEditor(start, event) {
    detail.hidden = true;
    form.hidden = false;
    editingId = event?.event_id ?? null;
    editorStatus.textContent = "";
    editorHeading.textContent = editingId === null ? "새 일정" : "일정 수정";
    field("title").value = event?.title ?? "";
    field("category").value = event?.category ?? "";
    field("description").value = event?.description ?? "";
    field("visibility").value = event?.visibility ?? "PRIVATE";
    const starts = event ? kzDate(event.starts_at) : start;
    const ends = event ? kzDate(event.ends_at) : new Date(start.getTime() + 3_600_000);
    setDate("start", starts);
    setDate("end", ends);
    field("start_time").value = time(starts);
    field("end_time").value = time(ends);
    closePicker();
    repeatOptions.hidden = editingId !== null;
    field("repeat_pattern").value = "NONE";
    repeatDays.querySelectorAll("input").forEach((input) => { input.checked = false; });
    field("exclude_holidays").checked = true;
    field("repeat_until").value = "";
    toggleRepeatDetails();
    remove.hidden = editingId === null;
    if (!editor.open) editor.showModal();
    field("title").focus();
}

function setDate(target, date) {
    // 날짜 선택 칸과 시간 입력 칸을 분리하고, 저장할 때 두 값을 KST 시각으로 합친다.
    const value = asDate(date);
    chosenDates[target] = value;
    const trigger = document.querySelector("#" + target + "-date");
    trigger.textContent = value;
    trigger.setAttribute("aria-label", (target === "start" ? "시작일 " : "종료일 ") + value);
    trigger.classList.toggle("holiday", Boolean(holidays[value]));
    if (target === "start") field("repeat_until").min = value;
}

function closePicker() {
    if (pickerTarget) document.querySelector("#" + pickerTarget + "-date").setAttribute("aria-expanded", "false");
    pickerTarget = null;
    picker.hidden = true;
}

function openPicker(target) {
    if (pickerTarget === target) {
        closePicker();
        return;
    }
    closePicker();
    pickerTarget = target;
    const date = new Date(chosenDates[target] + "T00:00:00Z");
    pickerMonth = new Date(Date.UTC(date.getUTCFullYear(), date.getUTCMonth(), 1));
    document.querySelector("#" + target + "-date").setAttribute("aria-expanded", "true");
    picker.hidden = false;
    renderPicker();
    pickerGrid.querySelector('[aria-pressed="true"]')?.focus();
}

function renderPicker() {
    const month = pickerMonth.getUTCMonth();
    const first = monday(pickerMonth);
    const next = new Date(Date.UTC(pickerMonth.getUTCFullYear(), month + 1, 1));
    const cells = Math.ceil((next - first) / dayMs / 7) * 7;
    document.querySelector("#picker-heading").textContent =
        (pickerTarget === "start" ? "시작일" : "종료일") + " · " + pickerMonth.getUTCFullYear() + "년 " + (month + 1) + "월";
    pickerGrid.replaceChildren(...weekdays.map((day) => element("span", "", day)));
    for (let i = 0; i < cells; i++) {
        const date = stepDays(first, i);
        const value = asDate(date);
        const holiday = holidays[value];
        const choose = button(date.getUTCMonth() === month ? "" : "outside", String(date.getUTCDate()), () => {
            const target = pickerTarget;
            const previousStart = new Date(chosenDates.start + "T00:00:00Z");
            const previousEnd = new Date(chosenDates.end + "T00:00:00Z");
            setDate(target, date);
            if (target === "start") {
                const daySpan = Math.max(0, (previousEnd - previousStart) / dayMs);
                setDate("end", stepDays(date, daySpan));
            }
            closePicker();
            document.querySelector("#" + target + "-date").focus();
        }, holiday ? value + " " + holiday : value);
        choose.setAttribute("aria-pressed", String(chosenDates[pickerTarget] === value));
        choose.classList.toggle("holiday", Boolean(holiday));
        if (holiday) choose.title = holiday;
        pickerGrid.append(choose);
        appendHoliday(choose, date);
    }
}

function toggleRepeatDetails() {
    const pattern = field("repeat_pattern").value;
    const repeating = pattern !== "NONE";
    repeatDetails.hidden = !repeating;
    repeatDays.hidden = pattern !== "CUSTOM";
    repeatDays.disabled = pattern !== "CUSTOM";
    field("repeat_until").disabled = !repeating;
    field("repeat_until").required = repeating;
}

async function write(method, body, repeat = false) {
    const url = repeat ? api + "/repeat" : editingId === null ? api : api + "/" + editingId;
    save.disabled = true;
    remove.disabled = true;
    try {
        const result = await request(url, {
            method,
            headers: {"Content-Type": "application/json", "X-Calendar-CSRF": csrfToken},
            body: body ? JSON.stringify(body) : undefined
        });
        editor.close();
        await loadEvents();
        if (repeat) status.textContent = result.created_count + "개의 일정을 등록했어요.";
    } catch (error) {
        editorStatus.textContent = error.message;
    } finally {
        save.disabled = false;
        remove.disabled = false;
    }
}

form.onsubmit = (event) => {
    event.preventDefault();
    const fields = new FormData(form);
    const data = Object.fromEntries(fields);
    const schedule = {
        title: data.title, description: data.description, category: data.category, visibility: data.visibility,
        starts_at: chosenDates.start + "T" + data.start_time + ":00+09:00",
        ends_at: chosenDates.end + "T" + data.end_time + ":00+09:00"
    };
    if (!data.title.trim()) {
        editorStatus.textContent = "일정 제목을 입력해 주세요.";
        field("title").focus();
        return;
    }
    const starts = Date.parse(schedule.starts_at);
    const ends = Date.parse(schedule.ends_at);
    if (!Number.isFinite(starts) || !Number.isFinite(ends) || ends <= starts) {
        editorStatus.textContent = "종료 시각을 시작 시각보다 늦게 지정해 주세요.";
        field("end_time").focus();
        return;
    }
    if (editingId === null && data.repeat_pattern !== "NONE") {
        const firstDate = chosenDates.start;
        const maxYear = Number(firstDate.slice(0, 4)) + 2;
        // Java LocalDate.plusYears와 같은 기준으로 2월 29일을 보정한다.
        const leapYear = maxYear % 4 === 0 && (maxYear % 100 !== 0 || maxYear % 400 === 0);
        const monthDay = firstDate.slice(5);
        const lastDate = String(maxYear).padStart(4, "0") + "-" + (monthDay === "02-29" && !leapYear ? "02-28" : monthDay);
        if (!data.repeat_until || data.repeat_until < firstDate || data.repeat_until > lastDate) {
            editorStatus.textContent = "반복 종료일을 시작일부터 2년 이내로 선택해 주세요.";
            field("repeat_until").focus();
            return;
        }
        // 요일 체크박스는 같은 이름을 사용하므로 getAll로 선택값을 배열로 묶는다.
        const selectedDays = fields.getAll("repeat_days");
        if (data.repeat_pattern === "CUSTOM" && selectedDays.length === 0) {
            editorStatus.textContent = "반복할 요일을 한 개 이상 선택해 주세요.";
            repeatDays.querySelector("input").focus();
            return;
        }
        if (field("exclude_holidays").checked && [chosenDates.start, data.repeat_until]
                .some((date) => date < "2026-01-01" || date > "2027-12-31")) {
            editorStatus.textContent = "공휴일 제외는 2026~2027년 일정에 사용할 수 있어요.";
            return;
        }
        write("POST", {event: schedule, repeat_until: data.repeat_until,
            repeat_pattern: data.repeat_pattern, repeat_days: selectedDays,
            exclude_holidays: field("exclude_holidays").checked}, true);
        return;
    }
    write(editingId === null ? "POST" : "PUT", schedule);
};
document.querySelector("#start-date").onclick = () => openPicker("start");
document.querySelector("#end-date").onclick = () => openPicker("end");
for (const [id, step] of [["picker-prev", -1], ["picker-next", 1]]) {
    document.querySelector("#" + id).onclick = () => {
        pickerMonth = new Date(Date.UTC(pickerMonth.getUTCFullYear(), pickerMonth.getUTCMonth() + step, 1));
        renderPicker();
    };
}
field("repeat_pattern").onchange = () => {
    field("exclude_holidays").checked = field("repeat_pattern").value === "WEEKDAYS";
    toggleRepeatDetails();
};
remove.onclick = () => {
    if (window.confirm("이 일정과 연결된 알림을 삭제할까요?")) write("DELETE");
};
document.querySelector("#cancel").onclick = () => editor.close();
document.querySelector("#close-detail").onclick = () => editor.close();
document.querySelector("#create").onclick = () => openEditor(new Date(anchor.getTime() + 9 * 3_600_000));

const manager = document.querySelector("#event-manager");
const managerFilter = document.querySelector("#manager-filter");
const managerFields = managerFilter.elements;
const managerList = document.querySelector("#manager-list");
const managerStatus = document.querySelector("#manager-status");
const managerSelectAll = document.querySelector("#manager-select-all");
const managerDelete = document.querySelector("#manager-delete");
const managerClose = document.querySelector("#manager-close");
const managerCount = document.querySelector("#manager-count");
const selectedEvents = new Set();
let managedEvents = [];
let managerBusy = false;
let managerRequest = 0;

function managerResults() {
    const keyword = managerFields.namedItem("keyword").value.trim().toLocaleLowerCase("ko-KR");
    return managedEvents.filter((event) => event.title.toLocaleLowerCase("ko-KR").includes(keyword));
}

function syncManagerSelection(results) {
    const count = selectedEvents.size;
    managerSelectAll.disabled = managerBusy || results.length === 0;
    managerSelectAll.checked = results.length > 0 && count === results.length;
    managerSelectAll.indeterminate = count > 0 && count < results.length;
    managerDelete.disabled = managerBusy || count === 0;
    managerCount.textContent = results.length + "건 중 " + count + "건 선택";
}

function renderManager() {
    const results = managerResults();
    const visibleIds = new Set(results.map((event) => event.event_id));
    // 필터에서 숨겨진 일정은 선택에서 제외해 보이는 결과만 삭제한다.
    for (const id of selectedEvents) {
        if (!visibleIds.has(id)) selectedEvents.delete(id);
    }
    managerList.replaceChildren();
    for (const event of results) {
        const row = element("li");
        const label = element("label", "checkbox manager-item");
        const check = element("input");
        check.type = "checkbox";
        check.checked = selectedEvents.has(event.event_id);
        check.disabled = managerBusy;
        check.onchange = () => {
            if (check.checked) selectedEvents.add(event.event_id);
            else selectedEvents.delete(event.event_id);
            syncManagerSelection(results);
        };
        const content = element("span", "manager-title", event.title);
        const start = asInput(kzDate(event.starts_at)).replace("T", " ");
        const end = asInput(kzDate(event.ends_at)).replace("T", " ");
        content.append(element("time", "", start + " ~ " + end));
        label.append(check, content);
        row.append(label);
        managerList.append(row);
    }
    syncManagerSelection(results);
}

async function loadManagerEvents() {
    const sequence = ++managerRequest;
    const start = new Date(managerFields.namedItem("from").value + "T00:00:00Z");
    const end = stepDays(new Date(managerFields.namedItem("through").value + "T00:00:00Z"), 1);
    selectedEvents.clear();
    managedEvents = [];
    renderManager();
    if (!Number.isFinite(start.getTime()) || !Number.isFinite(end.getTime()) || end <= start) {
        managerStatus.textContent = "종료일을 시작일과 같거나 그 이후로 선택해 주세요.";
        managerFields.namedItem("through").focus();
        return;
    }
    if ((end - start) / dayMs > 45) {
        managerStatus.textContent = "조회 기간은 최대 45일이에요.";
        managerFields.namedItem("through").focus();
        return;
    }
    managerStatus.textContent = "일정을 불러오는 중…";
    const query = new URLSearchParams({start: localTimestamp(start), end: localTimestamp(end)});
    try {
        const data = await request(api + "?" + query);
        if (sequence !== managerRequest) return;
        managedEvents = data;
        managerStatus.textContent = data.length === 0 ? "이 기간에는 일정이 없어요." : "";
        renderManager();
    } catch (error) {
        if (sequence === managerRequest) managerStatus.textContent = error.message;
    }
}

document.querySelector("#manage-events").onclick = () => {
    const {start, end} = calendarView === "week" ? layout() : {
        start: new Date(Date.UTC(anchor.getUTCFullYear(), anchor.getUTCMonth(), 1)),
        end: new Date(Date.UTC(anchor.getUTCFullYear(), anchor.getUTCMonth() + 1, 1))
    };
    managerFields.namedItem("from").value = asDate(start);
    managerFields.namedItem("through").value = asDate(stepDays(end, -1));
    managerFields.namedItem("keyword").value = "";
    manager.showModal();
    loadManagerEvents();
};
managerFilter.onsubmit = (event) => {
    event.preventDefault();
    loadManagerEvents();
};
for (const name of ["from", "through"]) {
    managerFields.namedItem(name).oninput = () => {
        ++managerRequest;
        selectedEvents.clear();
        managedEvents = [];
        managerStatus.textContent = "바뀐 기간의 일정을 조회해 주세요.";
        renderManager();
    };
}
managerFields.namedItem("keyword").oninput = renderManager;
managerSelectAll.onchange = () => {
    selectedEvents.clear();
    if (managerSelectAll.checked) managerResults().forEach((event) => selectedEvents.add(event.event_id));
    renderManager();
};
managerClose.onclick = () => manager.close();
managerDelete.onclick = async () => {
    // 화면에서 선택한 일정 ID만 보내고, 서버가 소유권을 확인한 뒤 삭제한다.
    const eventIds = [...selectedEvents];
    if (!eventIds.length || !window.confirm("선택한 일정 " + eventIds.length + "건과 연결된 알림을 삭제할까요?")) return;
    managerBusy = true;
    managerClose.disabled = true;
    for (const field of managerFields) field.disabled = true;
    renderManager();
    try {
        const result = await request(api + "/bulk-delete", {
            method: "POST",
            headers: {"Content-Type": "application/json", "X-Calendar-CSRF": csrfToken},
            body: JSON.stringify({event_ids: eventIds})
        });
        const deletedIds = new Set(eventIds);
        managedEvents = managedEvents.filter((event) => !deletedIds.has(event.event_id));
        selectedEvents.clear();
        managerStatus.textContent = result.deleted_count + "건을 삭제했어요.";
        await loadEvents();
    } catch (error) {
        managerStatus.textContent = error.message;
    } finally {
        managerBusy = false;
        managerClose.disabled = false;
        for (const field of managerFields) field.disabled = false;
        renderManager();
    }
};
manager.addEventListener("cancel", (event) => {
    if (managerBusy) event.preventDefault();
});

document.querySelector("#today").onclick = () => { anchor = startOfDay(kzDate(Date.now())); loadEvents(); };
for (const [id, step] of [["previous", -1], ["next", 1]]) {
    document.querySelector("#" + id).onclick = () => {
        anchor = calendarView === "week"
            ? stepDays(anchor, step * 7)
            : new Date(Date.UTC(anchor.getUTCFullYear(), anchor.getUTCMonth() + step, 1));
        loadEvents();
    };
}
for (const button of viewButtons) {
    button.setAttribute("aria-pressed", String(button.dataset.calendarView === calendarView));
    button.onclick = () => {
        calendarView = button.dataset.calendarView;
        for (const option of viewButtons) option.setAttribute("aria-pressed", String(option.dataset.calendarView === calendarView));
        loadEvents();
    };
}
document.querySelector("#logout").onclick = async () => {
    try {
        await request("/api/session/logout", {method: "POST", headers: {"X-Calendar-CSRF": csrfToken}});
        location.replace("/");
    } catch (error) {
        status.textContent = error.message;
    }
};

Promise.all([request("/api/session"), request(api + "/holidays")]).then(([session, dates]) => {
    csrfToken = session.csrf_token;
    holidays = dates;
    return loadEvents();
}).catch((error) => { status.textContent = error.message; });

if (new URLSearchParams(location.search).has("create")) {
    document.querySelector("#create").click();
}
