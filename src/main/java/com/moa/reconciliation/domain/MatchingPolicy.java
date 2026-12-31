package com.moa.reconciliation.domain;

import java.util.List;

/** 입금을 누구에게 배정할지 정한다. 이름이 같다는 이유만으로는 배정하지 않는다. */
public class MatchingPolicy {

    public MatchResult match(Receipt receipt, List<Candidate> roster) {
        // TODO 배정 규칙 구현
        throw new UnsupportedOperationException("아직 구현하지 않음");
    }
}
