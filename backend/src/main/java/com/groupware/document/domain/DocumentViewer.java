package com.groupware.document.domain;

import com.groupware.document.domain.code.AccessBasisType;

public record DocumentViewer(
        AccessBasisType accessBasis,
        ApprovalAvailability availability,
        boolean withdrawable,
        boolean editable
) {
}
