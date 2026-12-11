package min.boot.aicalendar.event;
// 프로젝트에 포함된 한국 공휴일 자료를 읽어 화면 표시와 반복 날짜 계산에 사용한다.

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class KoreanHolidays {

    private final Map<LocalDate, String> holidays;

    public KoreanHolidays() throws IOException {
        ClassPathResource resource = new ClassPathResource("calendar/korean-holidays.csv");
        Map<LocalDate, String> dates = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] entry = line.split(",", 2);
                dates.put(LocalDate.parse(entry[0]), entry[1]);
            }
        }
        holidays = Map.copyOf(dates);
    }

    public boolean covers(LocalDate date) {
        return date.getYear() == 2026 || date.getYear() == 2027;
    }

    public Map<LocalDate, String> dates() {
        return holidays;
    }
}
