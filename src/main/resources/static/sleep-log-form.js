// 파일 역할 — 취침·기상 입력과 수면 기록 목록의 화면 동작을 담당한다. 저장·수정·삭제의 최종 검사는 Spring Boot에서 읽는다.
// 두 달력에서 동일한 수면 기록 창과 저장 흐름을 사용한다.
const sleepLogsUrl = "/api/calendar/sleep-logs";

function koreanDateTime(value) {
    // 날짜 입력과 표시 모두 브라우저 설정에 관계없이 한국 시간을 사용한다.
    return new Date(new Date(value).getTime() + 9 * 60 * 60 * 1000).toISOString().slice(0, 16);
}

export function mountSleepLogForm(root, onSessionExpired, onSaved) {
    const abort = new AbortController();
    root.innerHTML = [
        '<button type="button" class="menu-link" data-sleep-open>수면 기록</button>',
        '<dialog class="sleep-dialog" aria-labelledby="sleep-log-heading">',
        '  <h2 id="sleep-log-heading">수면 기록</h2>',
        '  <form>',
        '    <h3 data-sleep-form-heading>새 기록</h3>',
        '    <button type="button" data-sleep-fill>최근 기록 시간으로 채우기</button>',
        '    <label>취침 날짜·시간 (KST) <input type="datetime-local" name="slept_at" required></label>',
        '    <label>기상 날짜·시간 (KST) <input type="datetime-local" name="woke_at" required></label>',
        '    <p role="status" data-sleep-error></p>',
        '    <div class="editor-actions">',
        '      <button type="button" data-sleep-cancel hidden>수정 취소</button>',
        '      <button type="button" data-sleep-close>닫기</button>',
        '      <button type="submit" class="primary">저장</button>',
        '    </div>',
        '  </form>',
        '  <section class="sleep-history" aria-labelledby="sleep-history-heading">',
        '    <h3 id="sleep-history-heading">수면 기록 목록</h3>',
        '    <label>조회 기간 <select data-sleep-range>',
        '      <option value="RECENT">최근 7일</option>',
        '      <option value="THIS_WEEK">이번 주</option>',
        '      <option value="LAST_WEEK">지난주</option>',
        '    </select></label>',
        '    <p role="status" data-sleep-list-status></p>',
        '    <button type="button" data-sleep-retry hidden>기록 다시 조회</button>',
        '    <ul class="sleep-history-list" data-sleep-list></ul>',
        '  </section>',
        '</dialog>',
        '<p class="sleep-notice" role="status" data-sleep-notice></p>'
    ].join("\n");

    const open = root.querySelector("[data-sleep-open]");
    const dialog = root.querySelector("dialog");
    const form = root.querySelector("form");
    const formHeading = root.querySelector("[data-sleep-form-heading]");
    const fill = root.querySelector("[data-sleep-fill]");
    const cancel = root.querySelector("[data-sleep-cancel]");
    const close = root.querySelector("[data-sleep-close]");
    const submit = form.querySelector('button[type="submit"]');
    const status = root.querySelector("[data-sleep-error]");
    const notice = root.querySelector("[data-sleep-notice]");
    const list = root.querySelector("[data-sleep-list]");
    const range = root.querySelector("[data-sleep-range]");
    const listStatus = root.querySelector("[data-sleep-list-status]");
    const retry = root.querySelector("[data-sleep-retry]");
    const sleptInput = form.elements.namedItem("slept_at");
    const wokeInput = form.elements.namedItem("woke_at");
    let editing = null;
    let saving = false;
    let listRequest;
    let fillRequest;

    function resetForm() {
        cancelFill();
        editing = null;
        form.reset();
        formHeading.textContent = "새 기록";
        submit.textContent = "저장";
        cancel.hidden = true;
        fill.hidden = false;
        status.textContent = "";
    }

    function edit(record) {
        if (saving) return;
        cancelFill();
        editing = record;
        fill.hidden = true;
        sleptInput.value = koreanDateTime(record.slept_at);
        wokeInput.value = koreanDateTime(record.woke_at);
        formHeading.textContent = "기록 수정";
        submit.textContent = "수정 저장";
        cancel.hidden = false;
        status.textContent = "";
        sleptInput.focus();
    }

    function listRow(record) {
        const row = document.createElement("li");
        const description = document.createElement("div");
        const wake = koreanDateTime(record.woke_at);
        const slept = koreanDateTime(record.slept_at);
        const minutes = Math.floor((Date.parse(record.woke_at) - Date.parse(record.slept_at)) / 60000);
        const day = document.createElement("strong");
        day.textContent = "기상일 " + wake.slice(0, 10) + " · " + Math.floor(minutes / 60) + "시간 " + minutes % 60 + "분";
        const times = document.createElement("span");
        times.textContent = slept.replace("T", " ") + " ~ " + wake.replace("T", " ");
        description.append(day, times);

        const actions = document.createElement("div");
        for (const [label, handler] of [["수정", () => edit(record)], ["삭제", () => remove(record)]]) {
            const button = document.createElement("button");
            button.type = "button";
            button.textContent = label;
            button.setAttribute("aria-label", wake.replace("T", " ") + " 기록 " + label);
            button.disabled = saving;
            button.onclick = handler;
            actions.append(button);
        }
        row.append(description, actions);
        return row;
    }

    async function loadRecords() {
        listRequest?.abort();
        const controller = new AbortController();
        listRequest = controller;
        list.replaceChildren();
        retry.hidden = true;
        listStatus.textContent = "수면 기록을 불러오는 중이에요.";
        try {
            const query = new URLSearchParams({range: range.value});
            const response = await fetch(sleepLogsUrl + "?" + query, {cache: "no-store", signal: controller.signal});
            if (controller.signal.aborted) return;
            if (response.status === 401) {
                onSessionExpired();
                return;
            }
            if (!response.ok) throw new Error("수면 기록 조회 실패");
            const records = await response.json();
            if (controller.signal.aborted) return;
            list.replaceChildren(...records.map(listRow));
            listStatus.textContent = records.length ? "" : "선택한 기간에 수면 기록이 없어요.";
        } catch {
            if (!controller.signal.aborted) {
                listStatus.textContent = "수면 기록을 불러오지 못했어요.";
                retry.hidden = false;
            }
        }
    }

    open.onclick = () => {
        notice.textContent = "";
        resetForm();
        dialog.showModal();
        loadRecords();
    };
    close.onclick = () => dialog.close();
    cancel.onclick = resetForm;
    retry.onclick = loadRecords;
    fill.onclick = fillRecentTimes;
    range.onchange = () => {
        if (editing) resetForm();
        loadRecords();
    };
    dialog.addEventListener("cancel", event => {
        if (saving) event.preventDefault();
    });
    dialog.addEventListener("close", () => {
        if (!dialog.open) {
            listRequest?.abort();
            cancelFill();
        }
    });
    form.addEventListener("input", () => {
        cancelFill();
        status.textContent = "";
    });

    function cancelFill() {
        fillRequest?.abort();
        fillRequest = undefined;
        fill.disabled = saving;
    }

    async function fillRecentTimes() {
        if (editing || saving || fillRequest) return;
        const controller = new AbortController();
        fillRequest = controller;
        fill.disabled = true;
        status.textContent = "최근 기록을 불러오는 중이에요.";
        try {
            const response = await fetch(sleepLogsUrl, {cache: "no-store", signal: controller.signal});
            if (controller.signal.aborted || !dialog.open) return;
            if (response.status === 401) {
                onSessionExpired();
                return;
            }
            if (!response.ok) throw new Error("최근 기록 조회 실패");
            const [latest] = await response.json();
            if (controller.signal.aborted || !dialog.open) return;
            if (!latest) {
                status.textContent = "최근 7일 기록이 없어요. 취침·기상 시간을 직접 입력해 주세요.";
                return;
            }

            const slept = koreanDateTime(latest.slept_at);
            const woke = koreanDateTime(latest.woke_at);
            const today = koreanDateTime(Date.now()).slice(0, 10);
            // 한국 시간으로 바꾼 날짜끼리 비교해 원래 기록의 날짜 간격을 보존한다.
            const midnight = date => Date.parse(date.slice(0, 10) + "T00:00:00Z");
            const dateGap = midnight(woke) - midnight(slept);
            const sleepDate = new Date(midnight(today) - dateGap).toISOString().slice(0, 10);
            sleptInput.value = sleepDate + slept.slice(10);
            wokeInput.value = today + woke.slice(10);
            status.textContent = woke.startsWith(today)
                ? "오늘 기상한 기록이 이미 있어요. 목록을 확인하거나 시간을 조정한 뒤 저장해 주세요."
                : "최근 기록의 시간을 채웠어요. 시간을 확인한 뒤 저장해 주세요.";
            wokeInput.focus();
        } catch {
            if (!controller.signal.aborted) status.textContent = "최근 기록을 불러오지 못했어요.";
        } finally {
            if (fillRequest === controller) cancelFill();
        }
    }

    function setSaving(value) {
        saving = value;
        cancelFill();
        range.disabled = value;
        retry.disabled = value;
        for (const control of [...form.elements, ...list.querySelectorAll("button")]) {
            control.disabled = value;
        }
    }

    async function changeRecord(method, record, data) {
        const target = record ? sleepLogsUrl + "/" + record.sleep_log_id : sleepLogsUrl;
        const deleting = method === "DELETE";
        setSaving(true);
        status.textContent = deleting ? "삭제 중이에요." : "저장 중이에요.";
        try {
            const signal = abort.signal;
            const session = await fetch("/api/session", {signal, cache: "no-store"});
            if (session.status === 401) {
                onSessionExpired();
                return;
            }
            if (!session.ok) throw new Error("로그인 상태를 확인할 수 없어요.");
            const {csrf_token} = await session.json();
            const response = await fetch(target, {
                method,
                signal,
                headers: {"Content-Type": "application/json", "X-Calendar-CSRF": csrf_token},
                body: data ? JSON.stringify(data) : undefined
            });
            if (response.status === 401) {
                onSessionExpired();
                return;
            }
            if (response.status === 400) throw new Error("취침·기상 날짜와 시간을 확인해 주세요.");
            if (response.status === 409) throw new Error("이미 저장된 수면 기록과 시간이 겹쳐요. 기존 기록을 확인해 주세요.");
            if (response.status === 404) {
                resetForm();
                onSaved();
                await loadRecords();
                throw new Error("이 수면 기록을 찾을 수 없어요.");
            }
            if (!response.ok) throw new Error("수면 기록을 변경하지 못했어요. 다시 시도해 주세요.");

            resetForm();
            onSaved();
            if (method === "POST") {
                dialog.close();
                notice.textContent = "수면 기록을 저장했어요.";
                open.focus();
            } else {
                status.textContent = deleting ? "수면 기록을 삭제했어요." : "수면 기록을 수정했어요.";
                await loadRecords();
            }
        } catch (error) {
            if (!abort.signal.aborted) status.textContent = error.message;
        } finally {
            if (!abort.signal.aborted) setSaving(false);
        }
    }

    function remove(record) {
        if (!saving && window.confirm("이 수면 기록을 삭제할까요?")) {
            changeRecord("DELETE", record);
        }
    }

    function submittedTime(input, original) {
        // 수정하지 않은 항목의 초 단위 값은 보존한다.
        return original && input.value === koreanDateTime(original) ? original : input.value + "+09:00";
    }

    form.onsubmit = event => {
        event.preventDefault();
        if (saving || !form.reportValidity()) return;

        const slept_at = submittedTime(sleptInput, editing?.slept_at);
        const woke_at = submittedTime(wokeInput, editing?.woke_at);
        const slept = Date.parse(slept_at);
        const woke = Date.parse(woke_at);
        const now = Date.now();
        if (slept > now) {
            status.textContent = "취침 시각은 현재보다 늦을 수 없어요.";
            sleptInput.focus();
            return;
        }
        if (woke > now) {
            status.textContent = "기상 시각은 현재보다 늦을 수 없어요.";
            wokeInput.focus();
            return;
        }
        if (!Number.isFinite(slept) || !Number.isFinite(woke) || woke <= slept) {
            status.textContent = "기상 시각을 취침 시각보다 뒤로 입력해 주세요.";
            wokeInput.focus();
            return;
        }
        changeRecord(editing ? "PUT" : "POST", editing, {slept_at, woke_at});
    };

    return () => {
        abort.abort();
        listRequest?.abort();
        cancelFill();
        dialog.close();
        root.replaceChildren();
    };
}
