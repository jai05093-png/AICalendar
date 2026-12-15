// 파일 역할 — 회원 API 요청을 받아 입력을 읽고 Service를 호출한다. 주소와 HTTP 요청 방식은 매핑 어노테이션에서 확인한다.
package min.boot.aicalendar.user;
// 회원 CRUD의 HTTP 요청을 받아 서비스로 전달하고, 응답 DTO로 공개 필드를 제한한다.

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AppUserController {

    private final AppUserService appUserService;

    public AppUserController(AppUserService appUserService) {
        this.appUserService = appUserService;
    }

    @PostMapping("/api/users")
    @ResponseStatus(HttpStatus.CREATED)
    public AppUserCreateResponseDTO create(@RequestBody AppUserCreateRequestDTO request) {
        AppUser user = appUserService.create(request.email(), request.password(), request.display_name());
        return new AppUserCreateResponseDTO(
                user.getUser_id(), user.getEmail(), user.getDisplay_name(), user.getCreated_at());
    }

    @GetMapping("/api/users/{user_id}")
    public AppUserReadResponseDTO read(@PathVariable("user_id") Long user_id) {
        AppUser user = appUserService.read(user_id);
        return new AppUserReadResponseDTO(user.getUser_id(), user.getDisplay_name());
    }

    @PatchMapping("/api/users/{user_id}")
    public AppUserUpdateResponseDTO update(
            @PathVariable("user_id") Long user_id, @RequestBody AppUserUpdateRequestDTO request) {
        AppUser user = appUserService.update(user_id, request.display_name(), request.current_password());
        return new AppUserUpdateResponseDTO(user.getUser_id(), user.getDisplay_name());
    }

    @DeleteMapping("/api/users/{user_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("user_id") Long user_id, @RequestBody AppUserDeleteRequestDTO request) {
        appUserService.delete(user_id, request.current_password());
    }
}
