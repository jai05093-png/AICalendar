// 파일 역할 — 기존 로그인·회원가입 화면의 입력과 제출 동작을 처리한다. HTML의 폼과 서버 요청이 연결되는 곳이다.
// Spring Boot가 제공하는 기존 로그인·회원가입 화면의 폼 제출을 처리한다.
import { validateAccountInput } from "./account-validation.js";

const form = document.querySelector("#account-form");
const hint = document.querySelector("#account-status");
const signup = form.dataset.mode === "signup";
if (!signup && new URLSearchParams(location.search).has("joined")) {
    hint.textContent = "가입을 완료했어요. 이메일과 비밀번호로 로그인해 주세요.";
}

form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const button = form.querySelector("button");
    const data = Object.fromEntries(new FormData(form));
    if (button.disabled) return;
    const invalid = validateAccountInput(data, signup);
    if (invalid) {
        hint.textContent = invalid.message;
        form.elements.namedItem(invalid.field).focus();
        return;
    }
    button.disabled = true;
    hint.textContent = "";
    try {
        const response = await fetch(signup ? "/api/users" : "/api/session", {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify(data)
        });
        if (response.ok) {
            location.assign(signup ? "/?joined=1" : "/calendar");
            return;
        }
        hint.textContent = ({
            400: "입력값을 확인해 주세요.",
            401: "이메일 또는 비밀번호를 확인해 주세요.",
            409: "이미 등록된 이메일이에요."
        })[response.status] ?? "요청을 처리하지 못했어요.";
    } catch {
        hint.textContent = "서버에 연결할 수 없어요.";
    } finally {
        button.disabled = false;
    }
});
