// 파일 역할 — 수면 기록에 적용할 업무 규칙을 담는다. Controller가 넘긴 요청을 검토하고 저장·조회가 필요하면 Repository를 호출한다.
package min.boot.aicalendar.sleep;

import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import min.boot.aicalendar.user.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SleepLogService {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final SleepLogRepository repository;
    private final AppUserRepository users;

    public SleepLogService(SleepLogRepository repository, AppUserRepository users) {
        this.repository = repository;
        this.users = users;
    }

    @Transactional
    public SleepLogCreateResponseDTO create(Long user_id, SleepLogCreateRequestDTO request) {
        SleepPeriod period = validatePeriod(request);
        lockMember(user_id);
        requireNoOverlap(user_id, null, period);
        SleepLog log = repository.saveAndFlush(new SleepLog(user_id, period.slept_at(), period.woke_at()));
        return new SleepLogCreateResponseDTO(log.getSleep_log_id(), period.slept_at(), period.woke_at());
    }

    @Transactional
    public void update(Long user_id, Long sleep_log_id, SleepLogCreateRequestDTO request) {
        SleepPeriod period = validatePeriod(request);
        lockMember(user_id);
        if (repository.countOwned(sleep_log_id, user_id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "수면 기록을 찾을 수 없어요.");
        }
        requireNoOverlap(user_id, sleep_log_id, period);
        requireChangedRecord(repository.updateOwned(sleep_log_id, user_id, period.slept_at(), period.woke_at()));
    }

    @Transactional
    public void delete(Long user_id, Long sleep_log_id) {
        lockMember(user_id);
        requireChangedRecord(repository.deleteOwned(sleep_log_id, user_id));
    }

    private void lockMember(Long user_id) {
        // 같은 회원의 조회와 저장이 항상 한 트랜잭션씩 실행되도록 회원 행을 잠근다.
        users.lockForSleepLogWrite(user_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없어요."));
    }

    // 새 기록은 전체와 비교하고, 수정할 때는 현재 기록의 번호만 비교에서 제외한다.
    private void requireNoOverlap(Long user_id, Long excluded_id, SleepPeriod period) {
        if (repository.countOverlapping(user_id, excluded_id, period.slept_at(), period.woke_at()) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "이미 저장된 수면 기록과 시간이 겹쳐요. 기존 기록을 확인해 주세요.");
        }
    }

    @Transactional(readOnly = true)
    public List<SleepPeriod> readRecentPeriods(Long user_id) {
        return readRecentLogs(user_id).stream()
                .map(log -> new SleepPeriod(log.slept_at(), log.woke_at()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SleepLogRecordDTO> readRecentLogs(Long user_id) {
        return readLogs(user_id, LogRange.RECENT);
    }

    @Transactional(readOnly = true)
    public List<SleepLogRecordDTO> readLogs(Long user_id, LogRange range) {
        LocalDate today = LocalDate.now(SEOUL);
        LocalDate monday = mondayOf(today);
        return switch (range) {
            case RECENT -> readWakeDates(user_id, today.minusDays(6), today.plusDays(1));
            case THIS_WEEK -> readWakeDates(user_id, monday, today.plusDays(1));
            case LAST_WEEK -> readWakeDates(user_id, monday.minusWeeks(1), monday);
        };
    }

    public enum LogRange {
        RECENT, THIS_WEEK, LAST_WEEK
    }

    @Transactional(readOnly = true)
    public WeeklySleepInput readWeeklyComparison(Long user_id) {
        LocalDate today = LocalDate.now(SEOUL);
        LocalDate monday = mondayOf(today);
        var periods = readWakeDates(user_id, monday.minusWeeks(1), today.plusDays(1)).stream()
                .map(log -> new SleepPeriod(log.slept_at(), log.woke_at()))
                .toList();
        return new WeeklySleepInput(monday.toString(), today.toString(), periods);
    }

    public record WeeklySleepInput(String monday, String today, List<SleepPeriod> periods) {
    }

    private static LocalDate mondayOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    // 날짜 범위는 한국 시간 자정으로 바꾼다. 시작 자정은 포함하고 끝 자정은 제외한다.
    private List<SleepLogRecordDTO> readWakeDates(Long user_id, LocalDate start, LocalDate endExclusive) {
        return repository.findRecent(user_id, start.atStartOfDay(SEOUL).toOffsetDateTime(),
                endExclusive.atStartOfDay(SEOUL).toOffsetDateTime());
    }

    private void requireChangedRecord(int changed) {
        if (changed == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "수면 기록을 찾을 수 없어요.");
        }
    }

    private SleepPeriod validatePeriod(SleepLogCreateRequestDTO request) {
        OffsetDateTime slept_at = parseTime(request.slept_at(), "취침");
        OffsetDateTime woke_at = parseTime(request.woke_at(), "기상");
        OffsetDateTime now = OffsetDateTime.now(SEOUL);
        if (slept_at.isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "취침 시각은 현재보다 늦을 수 없어요.");
        }
        if (woke_at.isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "기상 시각은 현재보다 늦을 수 없어요.");
        }
        if (!woke_at.isAfter(slept_at)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "기상 시각은 취침 시각보다 뒤여야 합니다.");
        }
        return new SleepPeriod(slept_at, woke_at);
    }

    private OffsetDateTime parseTime(String value, String label) {
        if (value != null) {
            try {
                // Oracle의 TIMESTAMP 기본 정밀도에 맞춘 뒤 시간 순서를 검사한다.
                return OffsetDateTime.parse(value).truncatedTo(ChronoUnit.MICROS);
            } catch (DateTimeParseException ignored) {
                // 시간대가 없는 값도 아래의 입력 오류로 처리한다.
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " 날짜·시각과 시간대를 확인해 주세요.");
    }
}
