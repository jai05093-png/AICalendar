// 파일 역할 — 한 주의 날짜와 전달받은 일정 목록을 시간표로 그린다. 어떤 날짜와 시간을 표시할지는 weekDates.js의 계산도 함께 본다.
// API를 직접 호출하지 않는 표시 컴포넌트다. 받은 일정 배열을 시간표 칸에 배치한다.
import React from "react";
import { addDays, dateKey, eventsForDay, minuteLabel } from "./weekDates.js";

const weekdays = ["월", "화", "수", "목", "금", "토", "일"];
const periodDate = new Intl.DateTimeFormat("ko-KR", {month: "long", day: "numeric", timeZone: "UTC"});
const hours = Array.from({ length: 24 }, (_, index) => index);

// 24시간을 그리는 표에서 사용자가 처음 보기 편한 오전 위치로 스크롤한다.
function useMorningScroll(node) {
    if (node) node.scrollTop = 9 * node.querySelector(".hour-label").offsetHeight;
}

export function WeekCalendar({ weekStart, today, events, holidays }) {
    const days = weekdays.map((name, index) => ({ name, date: addDays(weekStart, index) }));
    return (
        <div className="calendar-scroll paper-week react-calendar-scroll" ref={useMorningScroll}>
            <section id="calendar" aria-label="주간 일정표">
                <div className="week-head">
                    <div>KST</div>
                    {days.map(({ name, date }) => {
                        const key = dateKey(date);
                        const holiday = holidays[key];
                        return (
                            <div key={key} className={[key === today && "today", holiday && "holiday", name === "일" && "weekend"].filter(Boolean).join(" ")}
                                aria-current={key === today ? "date" : undefined}>
                                <strong>{name}</strong><span className="week-date">{periodDate.format(date)}</span>
                                {holiday && <span className="holiday-name">{holiday}</span>}
                            </div>
                        );
                    })}
                </div>
                <div className="week-body">
                    <div aria-hidden="true">
                        {hours.map((hour) => <span key={hour} className="hour-label">{minuteLabel(hour * 60)}</span>)}
                    </div>
                    {days.map(({ name, date }) => {
                        const key = dateKey(date);
                        const { items, laneCount } = eventsForDay(events, date);
                        return <section className="day-column" key={key} aria-label={key + " " + name + "요일"}>
                            {hours.map((hour) => <div key={hour} className="slot" aria-hidden="true" />)}
                            {items.map(({ event, startMinute, endMinute, lane }) => {
                                // 하루 1,440분을 세로 길이 100%로 환산해 분 단위로 그린다.
                                const hoursLabel = minuteLabel(startMinute) + " ~ " + minuteLabel(endMinute);
                                return <article key={event.event_id} className="week-event react-week-event" data-category={event.category}
                                    aria-label={event.title + " " + hoursLabel} title={event.title + " " + hoursLabel}
                                    style={{
                                        top: startMinute / 14.4 + "%",
                                        height: (endMinute - startMinute) / 14.4 + "%",
                                        width: 100 / laneCount + "%",
                                        insetInlineStart: 100 * lane / laneCount + "%"
                                    }}>
                                    <strong>{event.title}</strong>
                                    <span>{hoursLabel}</span>
                                </article>;
                            })}
                        </section>;
                    })}
                </div>
            </section>
        </div>
    );
}
