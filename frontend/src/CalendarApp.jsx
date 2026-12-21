// 파일 역할 — React 달력에서 조회할 주와 API 응답을 관리한다. 화면을 그리는 부분은 WeekCalendar와 기능별 위젯으로 이어진다.
// 인증된 React 주간 달력의 날짜, 조회 결과, 오류·재시도 상태를 관리한다.
import React, { useEffect, useRef, useState } from "react";
import { mountReminderInbox } from "../../src/main/resources/static/reminder-inbox.js";
import { mountSleepChat } from "../../src/main/resources/static/sleep-chat.js";
import { mountSleepWidgets } from "../../src/main/resources/static/sleep-summary.js";
import { WeekCalendar } from "./WeekCalendar.jsx";
import { addDays, dateKey, monday, todayInKorea, weekQuery } from "./weekDates.js";

const periodDate = new Intl.DateTimeFormat("ko-KR", {month: "long", day: "numeric", timeZone: "UTC"});
const springPages = import.meta.env.DEV ? "http://localhost:8080" : "";

// 조회 요청과 오류 확인을 한 곳에 둔다. signal은 주를 이동할 때 이전 조회를 취소하는 데 쓰인다.
async function calendarRequest(path, signal) {
    const response = await fetch("/api/calendar/events" + path, { signal });
    if (response.status === 401) {
        const error = new Error("로그인이 필요해요.");
        error.status = 401;
        throw error;
    }
    if (!response.ok) throw new Error("일정을 불러오지 못했어요.");
    return response.json();
}

export function CalendarApp({ onSessionExpired, onLogout, loggingOut, logoutError }) {
    const sleepLogForm = useRef(null);
    const sleepSummary = useRef(null);
    const sleepChat = useRef(null);
    const reminderInbox = useRef(null);
    useEffect(() => mountSleepWidgets(sleepLogForm.current, sleepSummary.current, onSessionExpired), [onSessionExpired]);
    useEffect(() => mountSleepChat(sleepChat.current, onSessionExpired), [onSessionExpired]);
    useEffect(() => mountReminderInbox(reminderInbox.current, onSessionExpired), [onSessionExpired]);

    const [weekStart, setWeekStart] = useState(() => monday(todayInKorea()));
    const [holidays, setHolidays] = useState({});
    const [week, setWeek] = useState(null);
    const [refresh, setRefresh] = useState(0);
    // 다른 주로 이동했을 때 이전 주의 응답을 새 날짜 칸에 표시하지 않는다.
    const current = week?.key === dateKey(weekStart) && week?.refresh === refresh ? week : null;

    useEffect(() => {
        const controller = new AbortController();
        calendarRequest("/holidays", controller.signal).then(setHolidays).catch((error) => {
            if (!controller.signal.aborted && error.status === 401) onSessionExpired();
        });
        return () => controller.abort();
    }, [onSessionExpired]);

    useEffect(() => {
        const controller = new AbortController();
        const key = dateKey(weekStart);
        // 주가 바뀌면 새 조회를 시작하고, 이전 요청은 effect의 정리 함수에서 취소한다.
        calendarRequest("?" + weekQuery(weekStart), controller.signal)
            .then((events) => {
                if (!controller.signal.aborted) setWeek({ key, refresh, events });
            })
            .catch((error) => {
                if (controller.signal.aborted) return;
                if (error.status === 401) onSessionExpired();
                else setWeek({ key, refresh, error, events: [] });
            });
        return () => controller.abort();
    }, [weekStart, refresh, onSessionExpired]);

    return <div className="paper-sheet">
        <header className="planner-header">
            <strong className="brand"><span className="brand-clover" aria-hidden="true" />AI 캘린더</strong>
            <nav aria-label="캘린더 메뉴">
                <a className="menu-link" href={springPages ? "/" : "/calendar/react"} aria-current="page">달력</a>
                <a className="menu-link" href={springPages + "/board"}>모임</a>
                <a className="menu-link" href={springPages + "/calendar?friends"}>친구</a>
            </nav>
            <div className="header-actions">
                <div ref={sleepLogForm} className="sleep-log-form" />
                <div ref={sleepChat} />
                <div ref={reminderInbox} className="reminder-inbox" />
                <a className="menu-link primary" href={springPages + "/calendar?create"}>새 일정</a>
            </div>
        </header>
        <main className="planner">
            {logoutError && <p role="alert">{logoutError}</p>}
            <div className="toolbar">
                <div className="period-navigation" role="group" aria-label="주간 날짜 이동">
                    <span className="paper-calendar-icon" aria-hidden="true" />
                    <button type="button" aria-label="이전 주" onClick={() => setWeekStart((date) => addDays(date, -7))}>‹</button>
                    <h1>{weekStart.getUTCFullYear()}년 {periodDate.formatRange(weekStart, addDays(weekStart, 6))}</h1>
                    <button type="button" aria-label="다음 주" onClick={() => setWeekStart((date) => addDays(date, 7))}>›</button>
                </div>
                <div className="period-options">
                    <button type="button" onClick={() => setWeekStart(monday(todayInKorea()))}>오늘</button>
                    <a className="menu-link" href={springPages + "/calendar?view=month"}>월간</a>
                </div>
            </div>
            <section ref={sleepSummary} className="sleep-summary" aria-label="최근 7일 수면" />
            <p role="status">{current ? (current.error?.message ?? "") : "일정을 불러오는 중…"}</p>
            {current?.error && <button type="button" onClick={() => setRefresh((value) => value + 1)}>다시 조회</button>}
            <WeekCalendar weekStart={weekStart} today={dateKey(todayInKorea())}
                events={current?.events ?? []} holidays={holidays} />
            <div className="paper-utilities">
                <a className="menu-link" href={springPages + "/calendar"}>일정 관리</a>
                <button type="button" onClick={onLogout} disabled={loggingOut}>
                    {loggingOut ? "로그아웃 중…" : "로그아웃"}
                </button>
            </div>
        </main>
    </div>;
}
