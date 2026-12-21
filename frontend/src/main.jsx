// 파일 역할 — 브라우저 HTML에 React 화면을 붙이는 시작점이다. 실제 로그인 상태와 화면 전환은 AuthApp부터 읽는다.
import React from "react";
import { createRoot } from "react-dom/client";
import { AuthApp } from "./AuthApp.jsx";
import "../../src/main/resources/static/planner.css";
import "./calendar.css";

// index.html의 root에 React를 연결하고, 인증 화면과 달력 화면의 전환은 AuthApp에 맡긴다.
createRoot(document.getElementById("root")).render(<AuthApp />);
