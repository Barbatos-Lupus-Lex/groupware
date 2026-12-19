package com.groupware.document.service.submit;

import com.groupware.account.AuthenticatedAccount;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SubmitDocumentCommandTest {

    @Test
    @DisplayName("로그인 정보, 경로의 문서 번호, 요청의 version으로 명령을 만들면 네 값이 자리가 바뀌지 않고 제 이름의 필드에 들어간다.")
    void createsCommandFromLoginPathAndBody() {
        AuthenticatedAccount authenticatedAccount = new AuthenticatedAccount(11L, 22L);

        SubmitDocumentCommand command = new SubmitDocumentCommand(authenticatedAccount, 33L, new SubmitDocumentRequest(4));

        assertThat(command)
                .extracting(created -> created.accountId(), created -> created.loginHistoryId(),
                        created -> created.documentId(), created -> created.version())
                .containsExactly(11L, 22L, 33L, 4);
    }
}
