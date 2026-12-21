// 파일 역할 — Expo 모바일 앱의 로그인과 달력 화면을 연결한다. 서버 요청은 calendarApi.js에서 이어진다.
// Expo 시안의 로그인과 주간 날짜 선택·일별 일정 조회 화면이다.
import React, { useEffect, useState } from "react";
import {
    ActivityIndicator, KeyboardAvoidingView, Pressable, ScrollView,
    StatusBar, StyleSheet, Text, TextInput, View
} from "react-native";
import { SafeAreaProvider, SafeAreaView } from "react-native-safe-area-context";
import { createCalendarApi } from "./calendarApi.js";
import { addDays, eventsOnDay, eventTime, startOfWeek, todayInKorea } from "./calendarDates.js";

const api = createCalendarApi();
const weekdays = ["월", "화", "수", "목", "금", "토", "일"];
const colors = {
    background: "#f3f6ef", paper: "#fdfffb", ink: "#26372a", muted: "#52665a",
    green: "#245c3a", leaf: "#388456", pale: "#edf5e8", line: "#d9e4d6", error: "#a82237"
};
const dateLabel = (date) => `${date.getUTCMonth() + 1}월 ${date.getUTCDate()}일`;

function Brand() {
    return (
        <View style={styles.brand}>
            <View style={styles.clover} accessible={false}>
                {[0, 1, 2, 3].map((leaf) => <View key={leaf} style={styles.leaf} />)}
            </View>
            <Text style={styles.brandText}>AI 캘린더</Text>
        </View>
    );
}

function Action({ children, onPress, primary = false, disabled = false, label }) {
    return (
        <Pressable accessibilityRole="button" accessibilityLabel={label}
            accessibilityState={{ disabled }} disabled={disabled} onPress={onPress}
            style={({ pressed }) => [styles.action, primary && styles.primary, (disabled || pressed) && styles.dimmed]}>
            <Text style={[styles.actionText, primary && styles.primaryText]}>{children}</Text>
        </Pressable>
    );
}

function Login({ onLogin, notice }) {
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [error, setError] = useState("");
    const [busy, setBusy] = useState(false);

    async function signIn() {
        if (busy || !email.trim() || !password) return;
        setBusy(true);
        setError("");
        try {
            await api.login(email.trim(), password);
            setPassword("");
            onLogin();
        } catch (failure) {
            setError(failure.message);
        } finally {
            setBusy(false);
        }
    }

    return (
        <KeyboardAvoidingView behavior="height" style={styles.fill}>
            <ScrollView keyboardShouldPersistTaps="handled" contentContainerStyle={styles.loginArea}>
                <View style={styles.loginPanel}>
                    <Brand />
                    <Text style={styles.title}>로그인</Text>
                    <Text style={styles.muted}>웹에서 사용하던 이메일로 로그인하세요.</Text>
                    <Text style={styles.label}>이메일</Text>
                    <TextInput style={styles.input} accessibilityLabel="이메일"
                        value={email} onChangeText={setEmail} keyboardType="email-address"
                        autoComplete="email" autoCapitalize="none" autoCorrect={false}
                        editable={!busy} maxLength={254} />
                    <Text style={styles.label}>비밀번호</Text>
                    <TextInput style={styles.input} accessibilityLabel="비밀번호"
                        value={password} onChangeText={setPassword} secureTextEntry
                        autoComplete="current-password" editable={!busy} onSubmitEditing={signIn} />
                    <Action onPress={signIn} primary disabled={busy || !email.trim() || !password}>
                        {busy ? "로그인 중…" : "로그인"}
                    </Action>
                    {(error || notice) ? <Text style={styles.error} accessibilityLiveRegion="polite">{error || notice}</Text> : null}
                </View>
            </ScrollView>
        </KeyboardAvoidingView>
    );
}

function Calendar({ onLogout, onExpired }) {
    const [day, setDay] = useState(todayInKorea);
    const [events, setEvents] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [retry, setRetry] = useState(0);
    const [loggingOut, setLoggingOut] = useState(false);
    const weekStart = startOfWeek(day);
    const weekTime = weekStart.getTime();
    const today = todayInKorea().getTime();
    const dayEvents = eventsOnDay(events, day);

    useEffect(() => {
        const controller = new AbortController();
        setEvents([]);
        setLoading(true);
        setError("");
        api.week(new Date(weekTime), controller.signal).then((items) => {
            if (!controller.signal.aborted) setEvents(items);
        }).catch((failure) => {
            if (controller.signal.aborted) return;
            if (failure.status === 401) onExpired();
            else setError(failure.message);
        }).finally(() => {
            if (!controller.signal.aborted) setLoading(false);
        });
        return () => controller.abort();
    }, [weekTime, retry, onExpired]);

    async function signOut() {
        if (loggingOut) return;
        setLoggingOut(true);
        try {
            await api.logout();
            onLogout();
        } catch (failure) {
            onLogout("서버에서 로그아웃을 확인하지 못했어요.");
        }
    }

    return (
        <View style={styles.fill}>
            <View style={styles.header}>
                <Brand />
                <Action onPress={signOut} disabled={loggingOut}>로그아웃</Action>
            </View>
            <ScrollView contentContainerStyle={styles.calendarContent}>
                <Text style={styles.title}>내 일정</Text>
                <View style={styles.weekHeader}>
                    <Text style={styles.period}>{dateLabel(weekStart)} ~ {dateLabel(addDays(weekStart, 6))}</Text>
                    <View style={styles.navigation}>
                        <Action onPress={() => setDay(todayInKorea())}>오늘</Action>
                        <Action onPress={() => setDay((date) => addDays(date, -7))} label="이전 주">‹</Action>
                        <Action onPress={() => setDay((date) => addDays(date, 7))} label="다음 주">›</Action>
                    </View>
                </View>
                <View style={styles.week}>
                    {weekdays.map((weekday, offset) => {
                        const date = addDays(weekStart, offset);
                        const selected = date.getTime() === day.getTime();
                        const isToday = date.getTime() === today;
                        return (
                            <Pressable key={weekday} accessibilityRole="button"
                                accessibilityLabel={`${dateLabel(date)} ${weekday}요일`}
                                accessibilityState={{ selected }} onPress={() => setDay(date)}
                                style={[styles.day, isToday && styles.today, selected && styles.selectedDay]}>
                                <Text style={[styles.weekday, selected && styles.primaryText]}>{weekday}</Text>
                                <Text style={[styles.dayNumber, selected && styles.primaryText]}>{date.getUTCDate()}</Text>
                            </Pressable>
                        );
                    })}
                </View>
                <Text style={styles.sectionTitle}>{dateLabel(day)} 일정</Text>
                {loading ? <ActivityIndicator color={colors.green} accessibilityLabel="일정 조회 중" /> : null}
                {error ? (
                    <View style={styles.eventCard}>
                        <Text style={styles.error} accessibilityLiveRegion="polite">{error}</Text>
                        <Action onPress={() => setRetry((value) => value + 1)}>다시 조회</Action>
                    </View>
                ) : null}
                {!loading && !error && dayEvents.length === 0
                    ? <Text style={styles.muted}>등록된 일정이 없어요.</Text> : null}
                {dayEvents.map((event) => (
                    <View key={event.event_id} style={styles.eventCard}>
                        <Text style={styles.eventTime}>{eventTime(event, day)}</Text>
                        <Text style={styles.eventTitle}>{event.title}</Text>
                        {event.category ? <Text style={styles.muted}>{event.category}</Text> : null}
                    </View>
                ))}
            </ScrollView>
        </View>
    );
}

export default function App() {
    const [loggedIn, setLoggedIn] = useState(false);
    const [notice, setNotice] = useState("");
    const onExpired = React.useCallback(() => {
        setNotice("로그인이 만료됐어요. 다시 로그인해 주세요.");
        setLoggedIn(false);
    }, []);

    return (
        <SafeAreaProvider>
            <SafeAreaView style={styles.safeArea}>
                <StatusBar barStyle="dark-content" />
                {loggedIn ? (
                    <Calendar onExpired={onExpired} onLogout={(message = "") => {
                        setNotice(message);
                        setLoggedIn(false);
                    }} />
                ) : (
                    <Login notice={notice} onLogin={() => {
                        setNotice("");
                        setLoggedIn(true);
                    }} />
                )}
            </SafeAreaView>
        </SafeAreaProvider>
    );
}

const styles = StyleSheet.create({
    safeArea: { flex: 1, backgroundColor: colors.background },
    fill: { flex: 1 },
    brand: { flexDirection: "row", alignItems: "center", gap: 9 },
    brandText: { color: colors.green, fontSize: 17, fontWeight: "700" },
    clover: { width: 32, height: 32, padding: 6, borderRadius: 10, flexDirection: "row", flexWrap: "wrap", backgroundColor: colors.pale },
    leaf: { width: 9, height: 9, borderRadius: 7, margin: 0.5, backgroundColor: colors.leaf },
    loginArea: { flexGrow: 1, justifyContent: "center", padding: 18 },
    loginPanel: { width: "100%", maxWidth: 440, alignSelf: "center", padding: 22, gap: 10, borderRadius: 18, borderWidth: 1, borderColor: colors.line, backgroundColor: colors.paper },
    title: { fontSize: 27, fontWeight: "700", color: colors.ink },
    muted: { color: colors.muted, fontSize: 14 },
    label: { fontWeight: "600", color: colors.ink, marginTop: 5 },
    input: { minHeight: 46, borderColor: "#b7c8ba", borderWidth: 1, borderRadius: 8, paddingHorizontal: 12, color: colors.ink, fontSize: 16, backgroundColor: colors.paper },
    action: { minHeight: 42, minWidth: 39, borderRadius: 8, paddingHorizontal: 10, alignItems: "center", justifyContent: "center", borderWidth: 1, borderColor: colors.line, backgroundColor: colors.paper },
    primary: { backgroundColor: colors.green, borderColor: colors.green },
    actionText: { fontSize: 14, color: colors.green, fontWeight: "600" },
    primaryText: { color: "#fff" },
    dimmed: { opacity: 0.55 },
    error: { color: colors.error },
    header: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", paddingHorizontal: 16, paddingVertical: 8, borderBottomWidth: 1, borderColor: colors.line, backgroundColor: colors.paper },
    calendarContent: { padding: 14, gap: 12 },
    weekHeader: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", gap: 8, flexWrap: "wrap" },
    period: { color: colors.ink, fontWeight: "700", fontSize: 15 },
    navigation: { flexDirection: "row", gap: 5 },
    week: { flexDirection: "row", gap: 3 },
    day: { flex: 1, minHeight: 60, borderRadius: 9, alignItems: "center", justifyContent: "center", gap: 2, backgroundColor: colors.paper },
    today: { borderColor: colors.leaf, borderWidth: 1 },
    selectedDay: { backgroundColor: colors.green, borderColor: colors.green },
    weekday: { color: colors.muted, fontSize: 12 },
    dayNumber: { color: colors.ink, fontWeight: "700", fontSize: 16 },
    sectionTitle: { fontSize: 18, fontWeight: "700", color: colors.ink, marginTop: 6 },
    eventCard: { padding: 12, gap: 4, borderRadius: 10, borderWidth: 1, borderColor: colors.line, backgroundColor: colors.paper },
    eventTime: { color: colors.green, fontWeight: "650", fontSize: 13 },
    eventTitle: { color: colors.ink, fontWeight: "700", fontSize: 16 }
});
