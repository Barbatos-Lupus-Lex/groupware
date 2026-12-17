package com.groupware.document.domain;

import com.groupware.organization.DepartmentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ApprovalLineStepsTest {

    private static final LocalDateTime ARRIVED_AT = LocalDateTime.of(2026, 12, 16, 9, 0);
    private static final ApprovalStep FIRST_SEAT = new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장",
            11L, 11L, ApproverType.HEAD);
    private static final ApprovalStep SECOND_SEAT = new ApprovalStep(2, "경영지원실", DepartmentType.OFFICE, "실장",
            12L, 12L, ApproverType.HEAD);

    @Test
    @DisplayName("지금 차례인 결재 칸이 둘이면 만들 수 없다.")
    void twoCurrentStepsAreRejected() {
        List<ApprovalLineStep> steps = List.of(
                ApprovalLineStep.restore(FIRST_SEAT, ApprovalLineStatus.CURRENT, ARRIVED_AT),
                ApprovalLineStep.restore(SECOND_SEAT, ApprovalLineStatus.CURRENT, ARRIVED_AT));

        assertThatThrownBy(() -> new ApprovalLineSteps(steps))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("칸을 차례와 다르게 받아도 지금 칸의 다음 칸은 차례가 하나 큰 칸이다.")
    void nextStepFollowsStepOrder() {
        ApprovalLineSteps steps = new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(SECOND_SEAT, ApprovalLineStatus.WAITING, null),
                ApprovalLineStep.restore(FIRST_SEAT, ApprovalLineStatus.CURRENT, ARRIVED_AT)));

        ApprovalLineStep current = steps.current().orElseThrow();

        assertThat(current.getStep()).isEqualTo(1);
        assertThat(steps.nextOf(current).orElseThrow().getStep()).isEqualTo(2);
    }

    @Test
    @DisplayName("기다리는 칸은 승인할 수 없고, 지금 차례인 칸에는 다시 차례가 올 수 없다.")
    void stepStatusGuardsApproveAndArrive() {
        ApprovalLineStep waiting = ApprovalLineStep.restore(SECOND_SEAT, ApprovalLineStatus.WAITING, null);
        ApprovalLineStep current = ApprovalLineStep.restore(FIRST_SEAT, ApprovalLineStatus.CURRENT, ARRIVED_AT);
        ApprovalProcess process = new ApprovalProcess(12L, ApprovalProcessType.SELF, ARRIVED_AT, null,
                new ApproverSignature("이실장", "경영지원실", "이사", "실장"));

        assertThatThrownBy(() -> waiting.approve(process))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> current.arrive(ARRIVED_AT))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("기다리는 칸은 반려할 수 없고, 사유 없이는 반려할 수 없으며, 끝난 칸은 중단할 수 없다.")
    void stepStatusGuardsRejectAndStop() {
        ApprovalLineStep waiting = ApprovalLineStep.restore(SECOND_SEAT, ApprovalLineStatus.WAITING, null);
        ApprovalLineStep current = ApprovalLineStep.restore(FIRST_SEAT, ApprovalLineStatus.CURRENT, ARRIVED_AT);
        ApproverSignature signature = new ApproverSignature("김팀장", "인사팀", "부장", "팀장");
        ApprovalProcess withReason = new ApprovalProcess(11L, ApprovalProcessType.SELF, ARRIVED_AT, "다시 써 주세요",
                signature);
        ApprovalProcess withoutReason = new ApprovalProcess(11L, ApprovalProcessType.SELF, ARRIVED_AT, null,
                signature);
        ApprovalLineStep rejected = current.reject(withReason);

        assertThatThrownBy(() -> waiting.reject(withReason))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> current.reject(withoutReason))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> rejected.stop())
                .isInstanceOf(IllegalStateException.class);
    }
}
