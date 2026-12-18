package com.groupware.document.domain;

import java.time.Duration;

public record DocumentViewLog(int submissionRound, AccessBasisType accessBasis) {

    static final Duration REOPEN_WINDOW = Duration.ofMinutes(10);
}
