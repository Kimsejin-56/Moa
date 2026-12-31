package com.moa.reconciliation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("배정 규칙 구현 전")
class MatchingPolicyTest {

    private static final List<Candidate> ROSTER = List.of(
            new Candidate("R01", "다은"),
            new Candidate("R05", "지우"),
            new Candidate("R06", "지우"));

    private final MatchingPolicy policy = new MatchingPolicy();

    @Test
    void sameNameWithoutCodeIsAmbiguous() {
        var result = policy.match(receipt("지우", null), ROSTER);

        assertThat(result.reason()).isEqualTo(MatchReason.AMBIGUOUS);
        assertThat(result.candidateCodes()).containsExactlyInAnyOrder("R05", "R06");
        assertThat(result.assignee()).isEmpty();
    }

    @Test
    void singleNameWithoutCodeStillRequiresReview() {
        var result = policy.match(receipt("다은", null), ROSTER);

        assertThat(result.reason()).isEqualTo(MatchReason.REVIEW_REQUIRED);
        assertThat(result.candidateCodes()).containsExactly("R01");
        assertThat(result.assignee()).isEmpty();
    }

    @Test
    void unknownNameWithoutCodeIsUnmatched() {
        var result = policy.match(receipt("미상", null), ROSTER);

        assertThat(result.reason()).isEqualTo(MatchReason.UNMATCHED);
        assertThat(result.candidateCodes()).isEmpty();
        assertThat(result.assignee()).isEmpty();
    }

    @Test
    void codeAndNameTogetherAreAssignedEvenWhenNameIsShared() {
        var result = policy.match(receipt("지우", "R06"), ROSTER);

        assertThat(result.reason()).isEqualTo(MatchReason.MATCHED);
        assertThat(result.assignee()).contains("R06");
    }

    @Test
    void codeWithDifferentNameIsNotAssigned() {
        assertThat(policy.match(receipt("다은", "R06"), ROSTER).assignee()).isEmpty();
    }

    @Test
    void unknownCodeIsNotAssigned() {
        assertThat(policy.match(receipt("다은", "R99"), ROSTER).assignee()).isEmpty();
    }

    private static Receipt receipt(String payerLabel, String registrationCode) {
        return new Receipt("TX-TEST", payerLabel, Optional.ofNullable(registrationCode), 50_000L);
    }
}
