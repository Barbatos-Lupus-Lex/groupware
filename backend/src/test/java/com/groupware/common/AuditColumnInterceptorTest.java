package com.groupware.common;

import com.groupware.account.WithFirstAdmin;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuditColumnInterceptorTest {

    private static final LocalDateTime STALE_TIME = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final Long STALE_ACCOUNT_ID = 0L;

    @Autowired
    private AuditTestGradeMapper mapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CurrentAccountProvider currentAccountProvider;

    @Autowired
    private Clock clock;

    @Test
    @WithFirstAdmin
    @DisplayName("INSERT하면 등록자, 등록 시각, 수정자, 수정 시각들을 현재 로그인한 계정과 현재 시각으로 채운다")
    void fillsCreatedAndUpdatedColumnsOnInsert() {
        GradeRow row = GradeRow.active(testName());
        Long adminId = currentAccountProvider.currentAccountId();

        LocalDateTime before = LocalDateTime.now(clock);
        mapper.insert(row);
        LocalDateTime after = LocalDateTime.now(clock);

        AuditColumns saved = read(row.gradeId);

        assertThat(saved.createdBy()).isEqualTo(adminId);
        assertThat(saved.updatedBy()).isEqualTo(adminId);
        assertThat(saved.createdAt()).isEqualTo(saved.updatedAt());
        assertThat(saved.createdAt()).isBetween(before.minus(1, ChronoUnit.MICROS), after.plus(1, ChronoUnit.MICROS));
    }

    @Test
    @WithFirstAdmin
    @DisplayName("UPDATE하면 객체에 남아 있던 옛 수정자·수정 시각을 덮어쓰고, 등록자·등록 시각은 그대로 둔다")
    void overwritesOnlyUpdatedColumnsOnUpdate() {
        GradeRow row = GradeRow.active(testName());
        mapper.insert(row);
        AuditColumns inserted = read(row.gradeId);

        row.gradeName = testName();
        row.updatedAt = STALE_TIME;
        row.updatedBy = STALE_ACCOUNT_ID;
        mapper.updateName(row);

        AuditColumns updated = read(row.gradeId);
        assertThat(updated.createdAt()).isEqualTo(inserted.createdAt());
        assertThat(updated.createdBy()).isEqualTo(inserted.createdBy());
        assertThat(updated.updatedBy()).isEqualTo(currentAccountProvider.currentAccountId());
        assertThat(updated.updatedAt()).isAfterOrEqualTo(inserted.updatedAt);
    }

    @Test
    @DisplayName("로그인 정보 없이 쓰면 비워 두고 지나가지 않고 IllegalStateException으로 멈춘다(계정없음-ㄱ)")
    void failsWhenNoAccountIsLoggedIn() {
        GradeRow row = GradeRow.active(testName());
        assertThatThrownBy(() -> mapper.insert(row))
                .hasRootCauseInstanceOf(IllegalStateException.class);
    }

    private String testName() {
        return "TEST-감사-" + UUID.randomUUID().toString().substring(0, 0);
    }

    private AuditColumns read(Long gradeId) {
        return jdbcTemplate.queryForObject(
                "SELECT created_at, created_by, updated_at, updated_by FROM grade WHERE grade_id = ?", (rs, rowNum) -> new AuditColumns(
                        rs.getObject("created_at", LocalDateTime.class),
                        rs.getLong("created_by"),
                        rs.getObject("updated_at", LocalDateTime.class),
                        rs.getLong("updated_by")), gradeId
        );

    }

    private record AuditColumns(LocalDateTime createdAt, Long createdBy, LocalDateTime updatedAt, Long updatedBy) {
    }

}
