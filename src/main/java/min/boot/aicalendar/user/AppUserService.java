// 파일 역할 — 회원에 적용할 업무 규칙을 담는다. Controller가 넘긴 요청을 검토하고 저장·조회가 필요하면 Repository를 호출한다.
package min.boot.aicalendar.user;
// 회원 등록·인증·수정·삭제 규칙을 처리한다. 이메일 중복과 연결 데이터는 Oracle 제약과 함께 확인한다.

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AppUserService {

    private static final Pattern EMAIL_ADDRESS =
            Pattern.compile("[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?"
                    + "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)*");

    private final AppUserRepository appUserRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AppUserService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Transactional
    public AppUser create(String email, String password, String display_name) {
        String normalizedEmail = email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
        String normalizedDisplayName = display_name == null ? "" : display_name.strip();

        if (normalizedEmail.length() > 254 || !EMAIL_ADDRESS.matcher(normalizedEmail).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이메일 형식을 확인해 주세요.");
        }
        if (normalizedDisplayName.isEmpty() || normalizedDisplayName.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이름은 1자 이상 100자 이하로 입력해 주세요.");
        }
        if (password == null || password.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "비밀번호를 입력해 주세요.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "비밀번호는 72바이트 이내로 입력해 주세요.");
        }
        if (appUserRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 등록된 이메일입니다.");
        }

        String password_hash = passwordEncoder.encode(password);
        try {
            return appUserRepository.saveAndFlush(new AppUser(normalizedEmail, password_hash, normalizedDisplayName));
        } catch (DataIntegrityViolationException exception) {
            // 동시 요청이 중복 확인을 통과해도 Oracle의 이메일 UNIQUE 제약이 중복을 막는다.
            if (exception.getCause() instanceof ConstraintViolationException violation) {
                String constraintName = violation.getConstraintName();
                if (constraintName != null) {
                    String name = constraintName.replace("\"", "").toUpperCase(Locale.ROOT);
                    if (name.equals("UQ_APP_USER_EMAIL") || name.endsWith(".UQ_APP_USER_EMAIL")) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 등록된 이메일입니다.", exception);
                    }
                }
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public AppUser read(Long user_id) {
        // JpaRepository의 findById는 엔티티의 @Id 컬럼을 기준으로 조회한다.
        return appUserRepository.findById(user_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."));
    }

    @Transactional
    public AppUser update(Long user_id, String display_name, String current_password) {
        String normalizedDisplayName = display_name == null ? "" : display_name.strip();
        if (normalizedDisplayName.isEmpty() || normalizedDisplayName.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이름은 1자 이상 100자 이하로 입력해 주세요.");
        }

        AppUser user = verifyCurrentPassword(user_id, current_password);
        // 트랜잭션이 끝날 때 JPA가 관리 중인 회원의 표시 이름 변경을 저장한다.
        user.changeDisplayName(normalizedDisplayName);
        return user;
    }

    @Transactional
    public void delete(Long user_id, String current_password) {
        AppUser user = verifyCurrentPassword(user_id, current_password);
        try {
            appUserRepository.delete(user);
            // 여기서 SQL을 실행해 Oracle의 외래 키 오류를 409로 변환한다.
            appUserRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && violation.getErrorCode() == 2292) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "연결된 일정, 친구 관계, 게시글 또는 댓글이 있어 삭제할 수 없습니다.", exception);
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public void checkCurrentPassword(Long user_id, String current_password) {
        verifyCurrentPassword(user_id, current_password);
    }

    @Transactional(readOnly = true)
    public void checkBasicPassword(Long user_id, String current_password) {
        try {
            verifyCurrentPassword(user_id, current_password);
        } catch (ResponseStatusException exception) {
            // Basic 인증은 회원 없음과 비밀번호 불일치를 같은 401 응답으로 처리한다.
            int status = exception.getStatusCode().value();
            if (status == 400 || status == 403 || status == 404) {
                throw new BasicMemberAuthenticationException();
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public Long login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 일치하지 않습니다.");
        }
        AppUser user = appUserRepository.findByEmail(email.strip().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 일치하지 않습니다."));
        // 입력한 비밀번호를 저장된 BCrypt 해시와 비교한다. 저장된 해시를 복호화할 필요는 없다.
        if (!passwordEncoder.matches(password, user.getPassword_hash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 일치하지 않습니다.");
        }
        return user.getUser_id();
    }

    @Transactional(readOnly = true)
    public List<AppUserReadResponseDTO> searchMembers(Long user_id, String name) {
        String keyword = name == null ? "" : name.strip();
        if (keyword.isEmpty() || keyword.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "검색할 표시 이름을 입력해 주세요.");
        }
        return appUserRepository.findMembersByDisplayName(user_id, keyword, PageRequest.of(0, 20));
    }

    private AppUser verifyCurrentPassword(Long user_id, String current_password) {
        if (current_password == null || current_password.isBlank()
                || current_password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "현재 비밀번호의 입력값을 확인해 주세요.");
        }

        AppUser user = read(user_id);
        if (!passwordEncoder.matches(current_password, user.getPassword_hash())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "현재 비밀번호가 일치하지 않습니다.");
        }

        return user;
    }
}
