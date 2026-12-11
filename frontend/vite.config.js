import { defineConfig } from "vite";

export default defineConfig({
    server: {
        // 포트가 이미 사용 중이면 다른 포트를 선택하지 않고 알려 준다.
        host: "localhost",
        port: 5173,
        strictPort: true,
        proxy: {
            // 브라우저는 현재 화면 주소에서 /api를 호출하고 Vite가 Spring Boot에 전달한다.
            "/api": "http://127.0.0.1:8080"
        }
    }
});
