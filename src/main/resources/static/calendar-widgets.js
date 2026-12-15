// 파일 역할 — 달력에 함께 붙는 기능 화면을 연결한다. 수면과 알림의 세부 동작은 각 기능 파일에서 읽는다.
import { mountReminderInbox } from "./reminder-inbox.js";
import { mountSleepChat } from "./sleep-chat.js";
import { mountSleepWidgets } from "./sleep-summary.js";

const onSessionExpired = () => location.replace("/");
mountReminderInbox(document.querySelector("#reminder-inbox"), onSessionExpired);
mountSleepWidgets(document.querySelector("#sleep-log-form"), document.querySelector("#sleep-summary"), onSessionExpired);
mountSleepChat(document.querySelector("#sleep-chat"), onSessionExpired);
