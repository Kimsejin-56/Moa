package com.moa.reconciliation.domain;

/** 배정 후보가 되는 신청자. */
public record Candidate(String registrationCode, String displayName) {
}
