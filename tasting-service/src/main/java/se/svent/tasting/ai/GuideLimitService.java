package se.svent.tasting.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

// counts ai guide questions per user and day and stops at the daily limit
@Service
public class GuideLimitService {

    // the day changes at midnight swedish time, not utc
    private static final ZoneId SWEDEN = ZoneId.of("Europe/Stockholm");

    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final int dailyLimit;

    public GuideLimitService(JdbcTemplate jdbc, Clock clock, @Value("${app.ai.daily-limit}") int dailyLimit) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.dailyLimit = dailyLimit;
    }

    // true and counts one question, or false if the user already used all of today
    public boolean tryUse(Long userId) {
        LocalDate today = LocalDate.now(clock.withZone(SWEDEN));

        // first question today makes a new row with 1
        // later questions add 1, but only while the count is under the limit
        int changed = jdbc.update("""
                INSERT INTO ai_guide_usage (user_id, day, questions) VALUES (?, ?, 1)
                ON CONFLICT (user_id, day) DO UPDATE
                    SET questions = ai_guide_usage.questions + 1
                    WHERE ai_guide_usage.questions < ?
                """, userId, today, dailyLimit);

        // one row changed means the question was counted, zero means the limit was reached
        return changed == 1;
    }
}