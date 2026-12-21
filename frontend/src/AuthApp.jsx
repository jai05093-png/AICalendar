// 파일 역할 — React 웹의 로그인 화면과 로그인 상태를 관리한다. 화면을 열었을 때 세션을 확인하고, 로그인하면 달력 화면으로 이어진다.
// React에서 로그인·회원가입 폼과 인증 상태에 따른 화면 전환을 담당한다.
import React, { useCallback, useEffect, useState } from "react";
import { CalendarApp } from "./CalendarApp.jsx";
import { validateAccountInput } from "../../src/main/resources/static/account-validation.js";

// 페이지를 새로 열었을 때 서버에 로그인 세션이 남아 있는지 확인한다.
async function readSession(signal) {
    // 새로고침하면 React 상태는 사라지므로 브라우저 쿠키를 받은 서버에 세션 유효 여부를 묻는다.
    const response = await fetch("/api/session", { signal, cache: "no-store" });
    if (response.status === 401) return null;
    if (!response.ok) throw new Error("로그인 상태를 확인할 수 없어요. Spring Boot 실행 상태를 확인해 주세요.");
    return response.json();
}

// 입력과 제출을 담당하는 화면이다. 로그인 성공 이후의 화면 전환은 상위 AuthApp이 맡는다.
function AccountForm({ onLogin, notice }) {
    const [signup, setSignup] = useState(false);
    const [email, setEmail] = useState("");
    const [message, setMessage] = useState("");
    const [busy, setBusy] = useState(false);

    async function submit(event) {
        event.preventDefault();
        const form = event.currentTarget;
        const data = Object.fromEntries(new FormData(form));
        if (busy) return;
        const invalid = validateAccountInput(data, signup);
        if (invalid) {
            setMessage(invalid.message);
            form.elements.namedItem(invalid.field).focus();
            return;
        }
        setMessage("");
        setBusy(true);
        try {
            // 화면 형태는 공유하지만 가입은 회원 등록 API, 로그인은 세션 생성 API를 호출한다.
            const response = await fetch(signup ? "/api/users" : "/api/session", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(data)
            });
            if (!response.ok) {
                const messages = {
                    400: "입력값을 확인해 주세요.",
                    401: "이메일 또는 비밀번호를 확인해 주세요.",
                    409: "이미 등록된 이메일이에요."
                };
                setMessage(messages[response.status] ?? "요청을 처리하지 못했어요. Spring Boot 실행 상태를 확인해 주세요.");
                return;
            }
            form.reset();
            if (signup) {
                setSignup(false);
                setMessage("가입을 완료했어요. 이메일과 비밀번호로 로그인해 주세요.");
                return;
            }
            // 로그인 응답으로 세션 쿠키를 받은 뒤, 실제로 인증된 요청이 가능한지 다시 확인한다.
            const session = await readSession();
            if (!session) {
                setMessage("로그인 상태를 확인할 수 없어요. 다시 시도해 주세요.");
                return;
            }
            onLogin(session);
        } catch {
            setMessage("서버 응답을 확인할 수 없어요. 연결 상태를 확인해 주세요.");
        } finally {
            setBusy(false);
        }
    }

    return <div className="account">
        <main className="account-shell">
            <header className="account-brand"><p className="brand"><span className="brand-clover" aria-hidden="true" />AI 캘린더</p></header>
            <div className="account-art" aria-hidden="true"><div className="paper-calendar" /><span className="brand-clover" /></div>
            <section className="account-panel">
            <h1>{signup ? "회원가입" : "로그인"}</h1>
            <form onSubmit={submit} key={signup ? "signup" : "login"}>
                {signup && <label>표시 이름 <input name="display_name" autoComplete="nickname" maxLength={100} required /></label>}
                <label>이메일 <input type="email" name="email" autoComplete="username" maxLength={254}
                    value={email} onChange={(event) => setEmail(event.target.value)} required /></label>
                <label>비밀번호 <input type="password" name="password"
                    autoComplete={signup ? "new-password" : "current-password"} required /></label>
                <button type="submit" className="primary" disabled={busy}>
                    {busy ? "처리 중…" : signup ? "회원가입" : "로그인"}
                </button>
            </form>
            <p role="status">{message || (!signup && notice)}</p>
            <button type="button" disabled={busy} onClick={() => {
                setMessage("");
                setSignup((value) => !value);
            }}>
                {signup ? "로그인으로 돌아가기" : "회원가입"}
            </button>
        </section>
        </main>
    </div>;
}

export function AuthApp() {
    // undefined는 세션 확인 중, null은 로그아웃 상태, 객체는 인증이 확인된 상태다.
    const [session, setSession] = useState(undefined);
    const [retry, setRetry] = useState(0);
    const [startupError, setStartupError] = useState("");
    const [notice, setNotice] = useState("");
    const [loggingOut, setLoggingOut] = useState(false);
    const [logoutError, setLogoutError] = useState("");
    const onSessionExpired = useCallback(() => {
        setSession(null);
        setNotice("로그인이 만료됐어요. 다시 로그인해 주세요.");
    }, []);

    useEffect(() => {
        const controller = new AbortController();
        readSession(controller.signal).then((value) => {
            if (!controller.signal.aborted) setSession(value);
        }).catch((error) => {
            if (!controller.signal.aborted) setStartupError(error.message);
        });
        return () => controller.abort();
    }, [retry]);

    async function logout() {
        setLoggingOut(true);
        setLogoutError("");
        try {
            // 서버에서 세션을 폐기한 뒤 React 상태를 비워 로그인 화면으로 돌아간다.
            const response = await fetch("/api/session/logout", {
                method: "POST",
                headers: { "X-Calendar-CSRF": session.csrf_token }
            });
            if (!response.ok && response.status !== 401) throw new Error();
            setSession(null);
            setNotice("");
        } catch {
            setLogoutError("로그아웃하지 못했어요. 다시 시도해 주세요.");
        } finally {
            setLoggingOut(false);
        }
    }

    if (session === undefined) return <div className="account">
        <main className="account-panel">
            <p role="status">{startupError || "로그인 상태를 확인하고 있어요…"}</p>
            {startupError && <button type="button" onClick={() => {
                setStartupError("");
                setRetry((value) => value + 1);
            }}>다시 확인</button>}
        </main>
    </div>;
    if (!session) return <AccountForm notice={notice} onLogin={(value) => {
        setNotice("");
        setLogoutError("");
        setSession(value);
    }} />;
    return <CalendarApp onSessionExpired={onSessionExpired} onLogout={logout}
        loggingOut={loggingOut} logoutError={logoutError} />;
}
