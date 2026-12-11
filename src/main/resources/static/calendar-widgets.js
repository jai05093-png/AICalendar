import { mountReminderInbox } from "./reminder-inbox.js";
import { mountSleepChat } from "./sleep-chat.js";
import { mountSleepWidgets } from "./sleep-summary.js";

const onSessionExpired = () => location.replace("/");
mountReminderInbox(document.querySelector("#reminder-inbox"), onSessionExpired);
mountSleepWidgets(document.querySelector("#sleep-log-form"), document.querySelector("#sleep-summary"), onSessionExpired);
mountSleepChat(document.querySelector("#sleep-chat"), onSessionExpired);
