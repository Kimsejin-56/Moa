package com.moa.reconciliation.domain;

public enum MatchReason {
    /** 신청 코드와 이름이 모두 맞아 자동 배정한다. */
    MATCHED,
    /** 이름이 같은 후보가 둘 이상이다. */
    AMBIGUOUS,
    /** 사람이 확인해야 한다. */
    REVIEW_REQUIRED,
    /** 후보가 없다. */
    UNMATCHED
}
