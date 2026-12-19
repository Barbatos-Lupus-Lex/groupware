package com.groupware.document.service.draft;

public final class DraftRequestFixture {

    private DraftRequestFixture() {
    }

    public static CreateDraftRequest createRequest(Long formId, String title, String body, boolean urgent) {
        return new CreateDraftRequest(formId, title, new WorkingContent(body), urgent);
    }

    public static UpdateDraftRequest updateRequest(String title, String body, boolean urgent, Integer version) {
        return new UpdateDraftRequest(title, new WorkingContent(body), urgent, version);
    }
}
