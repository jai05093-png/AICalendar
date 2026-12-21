// 파일 역할 — 모바일 화면이 Spring Boot에 요청을 보내는 부분이다. 서버 주소와 HTTP 오류 처리를 화면 코드에서 재사용할 수 있게 모아 둔다.
// 모바일 시안은 기존 Spring Boot API와 세션을 사용해 로그인·조회·로그아웃을 처리한다.
import { addDays, asKoreanMidnight } from "./calendarDates.js";

const defaultUrl = process.env.EXPO_PUBLIC_API_URL || "http://10.0.2.2:8080";

export class CalendarApiError extends Error {
    constructor(message, status) {
        super(message);
        this.status = status;
    }
}

export function createCalendarApi(baseUrl = defaultUrl) {
    const origin = baseUrl.replace(/\/+$/, "");
    let sessionCookie = null;
    let csrfToken = null;

    async function request(path, { method = "GET", body, headers = {}, signal } = {}) {
        let response;
        try {
            response = await fetch(origin + path, {
                method,
                signal,
                credentials: "include",
                headers: {
                    Accept: "application/json",
                    ...(body ? { "Content-Type": "application/json" } : {}),
                    ...(sessionCookie ? { Cookie: sessionCookie } : {}),
                    ...headers
                },
                body: body ? JSON.stringify(body) : undefined
            });
        } catch (error) {
            if (signal?.aborted) throw error;
            throw new CalendarApiError("Spring Boot에 연결하지 못했어요. 서버 실행 상태를 확인해 주세요.");
        }
        if (!response.ok) {
            const message = response.status === 401
                ? "인증이 만료되었거나 로그인 정보가 올바르지 않아요."
                : `서버 요청을 완료하지 못했어요 (HTTP ${response.status}).`;
            throw new CalendarApiError(message, response.status);
        }
        return response;
    }

    return {
        async login(email, password) {
            sessionCookie = null;
            csrfToken = null;
            const result = await request("/api/session", { method: "POST", body: { email, password } });
            // Android의 쿠키 저장소를 사용하고, 노출되는 세션 쿠키도 메모리에서만 재사용한다.
            const cookieHeader = result.headers.get("set-cookie");
            sessionCookie = cookieHeader?.match(/(?:^|[,;]\s*)(JSESSIONID=[^;,\s]+)/i)?.[1] ?? null;
            let session;
            try {
                session = await (await request("/api/session")).json();
            } catch (error) {
                if (error.status === 401) {
                    throw new CalendarApiError("로그인 응답은 받았지만 앱에서 세션을 이어받지 못했어요.", 401);
                }
                throw error;
            }
            csrfToken = session.csrf_token;
        },
        async week(weekStart, signal) {
            const query = new URLSearchParams({
                start: asKoreanMidnight(weekStart),
                end: asKoreanMidnight(addDays(weekStart, 7))
            });
            return (await request("/api/calendar/events?" + query, { signal })).json();
        },
        async logout() {
            try {
                if (csrfToken) {
                    await request("/api/session/logout", {
                        method: "POST",
                        headers: { "X-Calendar-CSRF": csrfToken }
                    });
                }
            } catch (error) {
                if (error.status !== 401) throw error;
            } finally {
                sessionCookie = null;
                csrfToken = null;
            }
        }
    };
}
