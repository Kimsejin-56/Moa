package com.moa.reconciliation.domain;

import java.util.Optional;
import java.util.Set;

/**
 * 배정 판정.
 *
 * @param candidateCodes 총무에게 보여 줄 후보의 신청 코드
 * @param assignee       자동 배정된 신청 코드. 확정하지 못하면 비어 있다.
 */
public record MatchResult(MatchReason reason, Set<String> candidateCodes, Optional<String> assignee) {
}
