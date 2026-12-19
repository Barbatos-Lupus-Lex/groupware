package com.groupware.document.domain;

import com.groupware.document.domain.code.AccessBasisType;

import java.time.Duration;

public record DocumentViewLog(int submissionRound, AccessBasisType accessBasis) {

    static final Duration REOPEN_WINDOW = Duration.ofMinutes(10);
}
