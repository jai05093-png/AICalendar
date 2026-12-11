package min.boot.aicalendar.sleep;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SleepLogService {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final SleepLogRepository repository;

    public SleepLogService(SleepLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SleepLogCreateResponseDTO create(Long user_id, SleepLogCreateRequestDTO request) {
        SleepPeriod period = validatePeriod(request);
        SleepLog log = repository.saveAndFlush(new SleepLog(user_id, period.slept_at(), period.woke_at()));
        return new SleepLogCreateResponseDTO(log.getSleep_log_id(), period.slept_at(), period.woke_at());
    }

    @Transactional
    public void update(Long user_id, Long sleep_log_id, SleepLogCreateRequestDTO request) {
        SleepPeriod period = validatePeriod(request);
        requireChangedRecord(repository.updateOwned(sleep_log_id, user_id, period.slept_at(), period.woke_at()));
    }

    @Transactional
    public void delete(Long user_id, Long sleep_log_id) {
        requireChangedRecord(repository.deleteOwned(sleep_log_id, user_id));
    }

    @Transactional(readOnly = true)
    public List<SleepPeriod> readRecentPeriods(Long user_id) {
        return readRecentLogs(user_id).stream()
                .map(log -> new SleepPeriod(log.slept_at(), log.woke_at()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SleepLogRecordDTO> readRecentLogs(Long user_id) {
        // 목록과 요약은 모두 한국 시간 기준 기상일로 같은 7일을 조회한다.
        LocalDate today = LocalDate.now(SEOUL);
        var start = today.minusDays(6).atStartOfDay(SEOUL).toOffsetDateTime();
        var end = today.plusDays(1).atStartOfDay(SEOUL).toOffsetDateTime();
        return repository.findRecent(user_id, start, end);
    }

    private void requireChangedRecord(int changed) {
        if (changed == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "수면 기록을 찾을 수 없어요.");
        }
    }

    private SleepPeriod validatePeriod(SleepLogCreateRequestDTO request) {
        OffsetDateTime slept_at = parseTime(request.slept_at(), "취침");
        OffsetDateTime woke_at = parseTime(request.woke_at(), "기상");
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
