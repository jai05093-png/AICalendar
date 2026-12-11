package min.boot.aicalendar.user;
// APP_USER의 한 행을 나타낸다. 엔티티 필드는 Oracle 컬럼명에 맞추고 비밀번호는 BCrypt 해시로 보관한다.

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "APP_USER")
@DynamicUpdate
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "USER_ID")
    private Long user_id;

    @Column(name = "EMAIL", nullable = false, length = 254)
    private String email;

    @Column(name = "PASSWORD_HASH", nullable = false, length = 255)
    private String password_hash;

    @Column(name = "DISPLAY_NAME", nullable = false, length = 100)
    private String display_name;

    // Oracle이 설정한 등록 시각을 INSERT 직후 엔티티에 반영한다.
    @Generated
    @Column(name = "CREATED_AT", insertable = false, updatable = false)
    private OffsetDateTime created_at;

    protected AppUser() {
    }

    AppUser(String email, String password_hash, String display_name) {
        this.email = email;
        this.password_hash = password_hash;
        this.display_name = display_name;
    }

    public Long getUser_id() {
        return user_id;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplay_name() {
        return display_name;
    }

    public OffsetDateTime getCreated_at() {
        return created_at;
    }

    String getPassword_hash() {
        return password_hash;
    }

    void changeDisplayName(String display_name) {
        this.display_name = display_name;
    }
}
