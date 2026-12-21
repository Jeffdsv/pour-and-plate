package se.svent.tasting.ai;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import se.svent.tasting.TestcontainersConfiguration;
import se.svent.tasting.user.AppUser;
import se.svent.tasting.user.AppUserRepository;
import se.svent.tasting.user.Role;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

// checks that the guide stops at 40 questions a day and that users have their own counts
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.admin.password=test-password", "app.ai.daily-limit=5"})
@Import(TestcontainersConfiguration.class)
class GuideLimitServiceTest {

    @Autowired
    private GuideLimitService limits;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private JdbcTemplate jdbc;

    private Long svent;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM ai_guide_usage");
        svent = users.findByUsername("svent").orElseThrow().getId();
    }

    // question 5 is allowed, question 6 is refused
    @Test
    void stopsAtTheDailyLimit() {
        // pretend svent already asked 4 questions today
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Stockholm"));
        jdbc.update("INSERT INTO ai_guide_usage (user_id, day, questions) VALUES (?, ?, 4)", svent, today);

        assertThat(limits.tryUse(svent)).isTrue();
        assertThat(limits.tryUse(svent)).isFalse();
    }

    // someone else still has all their questions left
    @Test
    void eachUserHasTheirOwnCount() {
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Stockholm"));
        jdbc.update("INSERT INTO ai_guide_usage (user_id, day, questions) VALUES (?, ?, 40)", svent, today);

        Long erik = users.findByUsername("erik")
                .orElseGet(() -> users.save(new AppUser("erik", "Erik", "not used", Role.FRIEND)))
                .getId();

        assertThat(limits.tryUse(svent)).isFalse();
        assertThat(limits.tryUse(erik)).isTrue();
    }
}