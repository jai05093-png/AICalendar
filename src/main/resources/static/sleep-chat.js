// 파일 역할 — 달력의 챗봇 질문을 Spring Boot로 보내고 받은 답변을 표시한다. 답변을 만드는 흐름은 SleepLogController에서 이어진다.
// AI 챗봇은 기존 달력과 React 달력에서 공유한다.
export function mountSleepChat(root, onSessionExpired) {
    const abort = new AbortController();
    root.innerHTML = [
        '<button type="button" class="menu-link" data-chat-open>AI 챗봇</button>',
        '<dialog class="sleep-chat-dialog" aria-labelledby="sleep-chat-heading">',
        '  <h2 id="sleep-chat-heading">AI 챗봇</h2>',
        '  <form>',
        '    <label>질문 <input name="question" maxlength="250" required value="최근 7일 평균 수면시간과 기록 일수를 알려줘"></label>',
        '    <div class="chat-suggestions">',
        '      <button type="button" data-chat-example="최근 7일 평균 수면시간과 기록 일수를 알려줘">최근 7일 수면</button>',
        '      <button type="button" data-chat-example="이번 주와 지난주 평균 수면시간을 비교해 줘">주간 수면 비교</button>',
        '      <button type="button" data-chat-example="오늘 첫 일정이 뭐야?">오늘 첫 일정</button>',
        '      <button type="button" data-chat-example="오늘 일정 알려줘">오늘 일정 전체</button>',
        '      <button type="button" data-chat-example="내일 첫 일정이 뭐야?">내일 첫 일정</button>',
        '      <button type="button" data-chat-example="내일 일정 알려줘">내일 일정 전체</button>',
        '      <button type="button" data-chat-example="이번 주 일정 알려줘">이번 주 일정</button>',
        '      <button type="button" data-chat-example="다음 주 일정 알려줘">다음 주 일정</button>',
        '      <button type="button" data-chat-example="이번 달 일정 알려줘">이번 달 일정</button>',
        '      <button type="button" data-chat-example="다음 달 일정 알려줘">다음 달 일정</button>',
        '    </div>',
        '    <p class="sleep-chat-answer" role="status" data-chat-answer></p>',
        '    <div class="editor-actions">',
        '      <button type="button" data-chat-close>닫기</button>',
        '      <button type="submit" class="primary">질문하기</button>',
        '    </div>',
        '  </form>',
        '</dialog>'
    ].join("\n");

    const open = root.querySelector("[data-chat-open]");
    const dialog = root.querySelector("dialog");
    const close = root.querySelector("[data-chat-close]");
    const form = root.querySelector("form");
    const input = form.elements.namedItem("question");
    const submit = form.querySelector('button[type="submit"]');
    const answer = root.querySelector("[data-chat-answer]");
    let asking = false;

    open.onclick = () => dialog.showModal();
    close.onclick = () => dialog.close();
    for (const example of root.querySelectorAll("[data-chat-example]")) {
        example.onclick = () => {
            if (asking) return;
            input.value = example.dataset.chatExample;
            input.focus();
        };
    }
    form.onsubmit = async event => {
        event.preventDefault();
        if (asking || !form.reportValidity()) return;
        const question = input.value.trim();
        if (!question) {
            answer.textContent = "질문을 입력해 주세요.";
            return;
        }

        asking = true;
        submit.disabled = true;
        input.readOnly = true;
        answer.textContent = "질문에 필요한 기록을 확인하고 있어요.";
        try {
            const session = await fetch("/api/session", {signal: abort.signal, cache: "no-store"});
            if (session.status === 401) {
                onSessionExpired();
                return;
            }
            if (!session.ok) throw new Error("로그인 상태를 확인할 수 없어요.");
            const {csrf_token} = await session.json();
            const response = await fetch("/api/calendar/chat", {
                method: "POST",
                signal: abort.signal,
                headers: {"Content-Type": "application/json", "X-Calendar-CSRF": csrf_token},
                body: JSON.stringify({question})
            });
            if (response.status === 401) {
                onSessionExpired();
                return;
            }
            if (!response.ok) throw new Error("AI 챗봇을 불러오지 못했어요.");
            const result = await response.json();
            answer.textContent = result.answer;
            if (result.mode === "calculated") {
                answer.append(document.createElement("br"), "수면 기록을 계산한 결과예요.");
            }
        } catch (error) {
            if (!abort.signal.aborted) answer.textContent = error.message;
        } finally {
            asking = false;
            if (!abort.signal.aborted) {
                submit.disabled = false;
                input.readOnly = false;
            }
        }
    };

    return () => {
        abort.abort();
        dialog.close();
        root.replaceChildren();
    };
}

