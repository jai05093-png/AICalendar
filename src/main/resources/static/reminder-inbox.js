// 파일 역할 — 미확인 알림을 불러와 화면에 표시한다. 사용자가 확인했을 때 서버에 읽음 상태를 전달하는 흐름을 함께 본다.
// React와 기존 달력이 같은 알림함을 사용한다.
export function mountReminderInbox(root, onSessionExpired) {
    const abort = new AbortController();
    const shown = new Set();
    const readHere = new Set();
    const reading = new Set();
    let items = [];
    let active = null;
    let timer;

    function make(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text) node.textContent = text;
        return node;
    }

    const panel = make("details", "reminder-panel");
    const label = make("summary", "menu-link");
    const list = make("ul", "reminder-list");
    const toast = make("div", "reminder-toast");
    toast.setAttribute("role", "region");
    toast.setAttribute("aria-label", "새 알림");
    const status = make("p", "reminder-message");
    status.setAttribute("role", "status");
    panel.append(label, list);
    root.replaceChildren(panel, toast, status);

    async function request(path, options = {}) {
        const response = await fetch(path, { ...options, signal: abort.signal, cache: "no-store" });
        if (response.status === 401) onSessionExpired();
        if (!response.ok) throw new Error("알림을 처리하지 못했어요. 잠시 후 다시 시도해 주세요.");
        return response.status === 204 ? null : response.json();
    }

    async function markRead(id) {
        if (reading.has(id)) return;
        reading.add(id);
        render();
        try {
            const session = await request("/api/session");
            await request("/api/calendar/reminders/" + id + "/read", {
                method: "PUT",
                headers: {"X-Calendar-CSRF": session.csrf_token}
            });
            // 늦게 도착한 목록 응답에 포함되어도 읽은 알림은 다시 표시하지 않는다.
            readHere.add(id);
            items = items.filter(item => item.reminder_id !== id);
            status.textContent = "알림을 확인했어요.";
        } catch (error) {
            if (!abort.signal.aborted) status.textContent = error.message;
        } finally {
            reading.delete(id);
            if (!abort.signal.aborted) render();
        }
    }

    function row(item, inToast = false) {
        const element = make(inToast ? "div" : "li", "reminder-row");
        const button = make("button", "", "읽음");
        button.type = "button";
        button.setAttribute("aria-label", item.title + " 알림 읽음");
        button.disabled = reading.has(item.reminder_id);
        button.onclick = () => markRead(item.reminder_id);
        element.append(make("span", "", item.title), button);
        return element;
    }

    function render() {
        label.textContent = items.length ? "알림 " + items.length : "알림";
        const focusedRead = root.contains(document.activeElement) && document.activeElement.tagName === "BUTTON";
        list.replaceChildren(...(items.length ? items.map(item => row(item)) : [
            make("li", "reminder-empty", "미확인 알림이 없어요.")
        ]));
        if (active && !items.some(item => item.reminder_id === active.reminder_id)) active = null;
        if (!active) {
            active = items.find(item => !shown.has(item.reminder_id)) ?? null;
            if (active) shown.add(active.reminder_id);
        }
        toast.hidden = active === null;
        toast.replaceChildren(...(active ? [make("strong", "", "일정 알림"), row(active, true)] : []));
        if (focusedRead) label.focus();
    }

    async function poll() {
        try {
            const unread = await request("/api/calendar/reminders");
            const next = unread.filter(item => !readHere.has(item.reminder_id));
            if (next.length !== items.length || next.some((item, index) =>
                    item.reminder_id !== items[index].reminder_id || item.title !== items[index].title)) {
                items = next;
                render();
            }
        } catch (error) {
            if (!abort.signal.aborted) status.textContent = error.message;
        } finally {
            if (!abort.signal.aborted) timer = setTimeout(poll, 5000);
        }
    }

    render();
    poll();
    return () => {
        abort.abort();
        clearTimeout(timer);
        root.replaceChildren();
    };
}

