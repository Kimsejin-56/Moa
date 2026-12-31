package com.moa.reconciliation.domain;

import java.util.Optional;

/** 입금 한 건. 총무가 받은 내역에 신청 코드가 없을 수 있다. */
public record Receipt(String externalTxId, String payerLabel, Optional<String> registrationCode, long amountKrw) {
}
