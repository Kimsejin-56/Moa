package com.moa.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moa.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** 애플리케이션 검증을 거치지 않은 값도 DB가 막는지 확인한다. */
@IntegrationTest
@Transactional
@DisplayName("events 테이블 제약")
class EventTableTest {

    @Autowired
    JdbcTemplate jdbc;

    Long ownerId;

    @BeforeEach
    void setUp() {
        jdbc.update("INSERT INTO users (login_id, password_hash, display_name, created_at)"
                + " VALUES ('table-test', 'unused', '총무', UTC_TIMESTAMP(6))");
        ownerId = jdbc.queryForObject("SELECT id FROM users WHERE login_id = 'table-test'", Long.class);
    }

    @Test
    @DisplayName("최솟값은 저장한다")
    void acceptsMinimumValues() {
        assertThat(insert(ownerId, 1, 1, "2027-01-01 00:00:00.000001")).isEqualTo(1);
    }

    @ParameterizedTest(name = "{3}")
    @CsvSource({
            "0, 50000, 2027-01-10 00:00:00, ck_events_capacity",
            "6, 0, 2027-01-10 00:00:00, ck_events_fee",
            "6, 50000, 2027-01-01 00:00:00, ck_events_period",
    })
    @DisplayName("정원, 회비, 모집 기간이 잘못되면 막는다")
    void rejectsInvalidValues(int capacity, long feeKrw, String closesAt, String constraint) {
        assertThatThrownBy(() -> insert(ownerId, capacity, feeKrw, closesAt)).hasMessageContaining(constraint);
    }

    @Test
    @DisplayName("없는 사용자의 행사는 막는다")
    void rejectsUnknownOwner() {
        assertThatThrownBy(() -> insert(-1L, 6, 50_000, "2027-01-10 00:00:00"))
                .hasMessageContaining("fk_events_owner");
    }

    private int insert(Long ownerId, int capacity, long feeKrw, String closesAt) {
        return jdbc.update("""
                INSERT INTO events (owner_id, title, capacity, fee_krw, opens_at, closes_at, starts_at, created_at, updated_at)
                VALUES (?, '워크숍', ?, ?, '2027-01-01 00:00:00', ?, '2027-01-15 00:00:00', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, ownerId, capacity, feeKrw, closesAt);
    }
}
