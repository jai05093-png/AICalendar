// 파일 역할 — 모바일에서 날짜를 이동하고 날짜별 일정을 표시할 때 사용하는 한국 시간 계산을 모아 둔다.
// 모바일 일정 목록이 표시하는 KST 날짜와 시간 범위를 계산한다.
const dayMilliseconds = 86_400_000;
const kstMilliseconds = 9 * 3_600_000;

// UTC 형식의 Date로 한국 날짜를 계산해 기기의 시간대에 영향을 받지 않게 한다.
export function todayInKorea(now = Date.now()) {
    const date = new Date(now + kstMilliseconds).toISOString().slice(0, 10);
    return new Date(date + "T00:00:00Z");
}

export function addDays(date, days) {
    return new Date(date.getTime() + days * dayMilliseconds);
}

export function startOfWeek(date) {
    return addDays(date, -((date.getUTCDay() + 6) % 7));
}

export function asKoreanMidnight(date) {
    return date.toISOString().slice(0, 10) + "T00:00:00+09:00";
}

export function eventsOnDay(events, date) {
    const start = Date.parse(asKoreanMidnight(date));
    const end = start + dayMilliseconds;
    return events.filter((event) => Date.parse(event.starts_at) < end && Date.parse(event.ends_at) > start);
}

const timeLabel = new Intl.DateTimeFormat("ko-KR", {
    timeZone: "Asia/Seoul", hour: "2-digit", minute: "2-digit", hourCycle: "h23"
});

export function eventTime(event, day) {
    const dayStart = Date.parse(asKoreanMidnight(day));
    const dayEnd = dayStart + dayMilliseconds;
    const start = Date.parse(event.starts_at);
    const end = Date.parse(event.ends_at);
    return (start < dayStart ? "00:00" : timeLabel.format(start))
        + " ~ " + (end >= dayEnd ? "24:00" : timeLabel.format(end));
}
