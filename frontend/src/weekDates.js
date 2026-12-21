// 파일 역할 — 한국 시간 기준으로 주의 시작과 조회 날짜를 계산한다. 날짜 이동과 일정 표시가 같은 기준을 쓰게 돕는다.
// 주간 달력에서 사용하는 KST 날짜·조회 구간과 일정 배치 계산을 모아 둔다.
const dayMs = 86_400_000;
const kstOffset = 9 * 3_600_000;
const pad = (value) => String(value).padStart(2, "0");

// 날짜 이동에는 한국 날짜를 UTC 자정으로 표현하고, API에는 실제 +09:00 자정을 보낸다.
export function todayInKorea(now = Date.now()) {
    const date = new Date(now + kstOffset).toISOString().slice(0, 10);
    return new Date(date + "T00:00:00Z");
}

export function addDays(date, days) {
    return new Date(date.getTime() + days * dayMs);
}

export function monday(date) {
    return addDays(date, -((date.getUTCDay() + 6) % 7));
}

export function dateKey(date) {
    return date.toISOString().slice(0, 10);
}

// 화면에 표시하는 주의 시작일을 API 조회에 필요한 기간 형식으로 바꾼다.
export function weekQuery(start) {
    return new URLSearchParams({
        start: dateKey(start) + "T00:00:00+09:00",
        end: dateKey(addDays(start, 7)) + "T00:00:00+09:00"
    });
}

export function minuteLabel(minutes) {
    const whole = Math.floor(minutes);
    return pad(Math.floor(whole / 60)) + ":" + pad(whole % 60);
}

export function eventsForDay(events, date) {
    const midnight = date.getTime() - kstOffset;
    const nextMidnight = midnight + dayMs;
    const laneEnds = [];
    const items = events.flatMap((event) => {
        const start = Date.parse(event.starts_at);
        const end = Date.parse(event.ends_at);
        // 자정을 넘는 일정은 이 날짜에 겹치는 부분만 시간표에 표시한다.
        if (start >= nextMidnight || end <= midnight) return [];
        return [{
            event,
            startMinute: Math.max(0, (start - midnight) / 60_000),
            endMinute: Math.min(1440, (end - midnight) / 60_000)
        }];
    }).sort((a, b) => a.startMinute - b.startMinute);

    // 겹치는 일정은 서로 다른 열에 배치해 제목과 시간을 각각 읽을 수 있게 한다.
    for (const item of items) {
        const freeLane = laneEnds.findIndex((end) => end <= item.startMinute);
        item.lane = freeLane === -1 ? laneEnds.length : freeLane;
        laneEnds[item.lane] = item.endMinute;
    }
    return { items, laneCount: Math.max(1, laneEnds.length) };
}
