package com.groupware.document.domain;

public record DocumentViewer(AccessBasisType accessBasis, ApprovalAvailability availability, boolean withdrawable) {
}
