// 파일 역할 — HTTP Basic 인증에서 받은 회원 인증 정보를 다룬다. 모바일의 API 요청과 연결해 읽을 수 있다.
package min.boot.aicalendar.user;
// 기존 Basic 인증 API의 Authorization 헤더에서 회원 ID와 비밀번호를 읽는다.

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class BasicMemberCredentials {

    private final long user_id;
    private final String current_password;

    private BasicMemberCredentials(long user_id, String current_password) {
        this.user_id = user_id;
        this.current_password = current_password;
    }

    public static BasicMemberCredentials fromAuthorization(String authorization) {
        String prefix = "Basic ";
        if (authorization == null || !authorization.regionMatches(true, 0, prefix, 0, prefix.length())) {
            throw new BasicMemberAuthenticationException();
        }

        try {
            String credentials = new String(
                    Base64.getDecoder().decode(authorization.substring(prefix.length())), StandardCharsets.UTF_8);
            int separator = credentials.indexOf(':');
            if (separator <= 0) {
                throw new BasicMemberAuthenticationException();
            }
            return new BasicMemberCredentials(Long.parseLong(credentials.substring(0, separator)),
                    credentials.substring(separator + 1));
        } catch (IllegalArgumentException exception) {
            throw new BasicMemberAuthenticationException();
        }
    }

    public long getUser_id() {
        return user_id;
    }

    public String getCurrent_password() {
        return current_password;
    }
}
