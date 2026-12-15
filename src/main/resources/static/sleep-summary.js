// 파일 역할 — 서버에서 받은 수면 요약을 화면에 표시한다. 기록이 바뀐 뒤 화면을 다시 갱신하는 이유도 이 흐름에서 볼 수 있다.
import { mountSleepLogForm } from "./sleep-log-form.js";

// 두 화면에서 같은 API를 조회하고 저장 성공 후 즉시 다시 읽는다.
export function mountSleepWidgets(formRoot, summaryRoot, onSessionExpired) {
    let activeRequest;

    function show(message) {
        summaryRoot.querySelector("[data-sleep-summary-text]").textContent = message;
    }

    async function refresh() {
        activeRequest?.abort();
        const controller = new AbortController();
        activeRequest = controller;
        show("수면 요약을 불러오는 중이에요.");
        try {
            const response = await fetch("/api/calendar/sleep-summary", {
                cache: "no-store", signal: controller.signal
            });
            if (response.status === 401) {
                onSessionExpired();
                return;
            }
            if (!response.ok) throw new Error("수면 요약 요청 실패");
            const {average_minutes, recorded_days} = await response.json();
            if (controller.signal.aborted) return;
            if (recorded_days === 0) {
                show("최근 7일간 수면 기록이 없어요. · 0일 기록");
                return;
            }
            if (!Number.isFinite(average_minutes) || !Number.isInteger(recorded_days)) {
                throw new Error("잘못된 수면 요약");
            }
            const minutes = Math.round(average_minutes);
            const hours = Math.floor(minutes / 60);
            show("평균 " + hours + "시간 " + minutes % 60 + "분 · " + recorded_days + "일 기록");
        } catch {
            if (!controller.signal.aborted) show("수면 요약을 불러오지 못했어요.");
        }
    }

    // 상태 영역은 비워 두고 데이터를 불러온 뒤 텍스트만 바꾼다.
    summaryRoot.innerHTML = [
        '<h2>최근 7일 수면</h2>',
        '<p role="status" data-sleep-summary-text></p>'
    ].join("\n");
    const unmountForm = mountSleepLogForm(formRoot, onSessionExpired, refresh);
    refresh();

    return () => {
        activeRequest?.abort();
        unmountForm();
        summaryRoot.replaceChildren();
    };
}

