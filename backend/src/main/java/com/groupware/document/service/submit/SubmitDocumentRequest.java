package com.groupware.document.service.submit;

import jakarta.validation.constraints.NotNull;

public record SubmitDocumentRequest(
        @NotNull
        Integer version
        //문서가 저장될 때마다 1씩 늘어나고, 내가 본 뒤로 문서가 바뀌었는가를 확인하는 데 사용됨
        //문서를 이어쓸때도 불려서 1회 증가할 수 있다.
) {
}
