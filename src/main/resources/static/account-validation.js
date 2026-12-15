// 파일 역할 — 계정 화면에서 입력 형식을 확인하는 함수를 모아 둔다. 로그인·가입을 누르기 전에 입력 오류를 알려 주는 데 쓴다.
// 기존 화면과 React에서 계정 입력 규칙을 함께 사용한다.
export function validateAccountInput(data, signup) {
    if (signup && !data.display_name.trim()) {
        return {field: "display_name", message: "표시 이름을 입력해 주세요."};
    }
    if (!data.password.trim()) {
        return {field: "password", message: "비밀번호를 입력해 주세요."};
    }
    // BCrypt 제한은 글자 수가 아니라 UTF-8 바이트 수다.
    if (new TextEncoder().encode(data.password).length > 72) {
        return {field: "password", message: "비밀번호를 UTF-8 기준 72바이트 이내로 입력해 주세요."};
    }
    return null;
}
