package com.groupware.document.domain;

import com.groupware.document.domain.code.ApprovalLineStatus;
import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.code.ApproverType;
import com.groupware.document.domain.process.ApprovalProcess;
import com.groupware.document.domain.value.ApproverSignature;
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
    private static final ApprovalStep THIRD_SEAT = new ApprovalStep(3, "경영본부", DepartmentType.DIVISION, "본부장",
            13L, 13L, ApproverType.HEAD);
    private static final long DRAFTER_ID = 1L;
    private static final long KIM_TEAM_HEAD_ID = 11L;
    private static final long LEE_OFFICE_HEAD_ID = 12L;
    private static final long PARK_PROXY_ID = 21L;
    private static final long CHOI_EMPLOYEE_ID = 22L;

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
    @DisplayName("결재 칸 번호가 1번과 3번처럼 중간이 빠져 있으면 만들 수 없다.")
    void missingStepNumberIsRejected() {
        List<ApprovalLineStep> steps = List.of(
                ApprovalLineStep.restore(FIRST_SEAT, ApprovalLineStatus.CURRENT, ARRIVED_AT),
                ApprovalLineStep.restore(THIRD_SEAT, ApprovalLineStatus.WAITING, null));

        assertThatThrownBy(() -> new ApprovalLineSteps(steps))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("결재 칸 번호가 1번이 아니라 2번부터 시작하면 만들 수 없다.")
    void stepsNotStartingFromOneAreRejected() {
        List<ApprovalLineStep> steps = List.of(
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

    @Test
    @DisplayName("지금 칸의 결재자 이실장이면 본인 처리(SELF)다.")
    void approverHimselfCanProcessAsSelf() {
        ApprovalLineSteps steps = leeOfficeHeadTurn();

        assertThat(steps.availabilityFor(LEE_OFFICE_HEAD_ID, List.of(), DRAFTER_ID))
                .isEqualTo(ApprovalAvailability.SELF);
    }

    @Test
    @DisplayName("대결 배정이 박부장과 최대리로 겹쳐 있어도 이실장 본인은 본인 처리이고, 겹침 안내가 붙는다(SELF_WITH_PROXY_OVERLAP).")
    void approverHimselfIsWarnedWhenProxiesOverlap() {
        ApprovalLineSteps steps = leeOfficeHeadTurn();

        assertThat(steps.availabilityFor(LEE_OFFICE_HEAD_ID, List.of(PARK_PROXY_ID, CHOI_EMPLOYEE_ID), DRAFTER_ID))
                .isEqualTo(ApprovalAvailability.SELF_WITH_PROXY_OVERLAP);
    }

    @Test
    @DisplayName("이실장의 대결자가 박부장 한 명이면 박부장은 대결 처리(PROXY)다.")
    void singleProxyCanProcessAsProxy() {
        ApprovalLineSteps steps = leeOfficeHeadTurn();

        assertThat(steps.availabilityFor(PARK_PROXY_ID, List.of(PARK_PROXY_ID), DRAFTER_ID))
                .isEqualTo(ApprovalAvailability.PROXY);
    }

    @Test
    @DisplayName("대결 배정이 박부장과 최대리로 겹쳐 있으면 박부장은 처리할 수 없다(PROXY_OVERLAPPED).")
    void proxyCannotProcessWhenProxiesOverlap() {
        ApprovalLineSteps steps = leeOfficeHeadTurn();

        assertThat(steps.availabilityFor(PARK_PROXY_ID, List.of(PARK_PROXY_ID, CHOI_EMPLOYEE_ID), DRAFTER_ID))
                .isEqualTo(ApprovalAvailability.PROXY_OVERLAPPED);
    }

    @Test
    @DisplayName("지금 칸의 결재자도 대결자도 아닌 김팀장은 할 수 있는 처리가 없다(NONE).")
    void approverOfAnotherStepHasNothingToProcess() {
        ApprovalLineSteps steps = leeOfficeHeadTurn();

        assertThat(steps.availabilityFor(KIM_TEAM_HEAD_ID, List.of(PARK_PROXY_ID), DRAFTER_ID))
                .isEqualTo(ApprovalAvailability.NONE);
    }

    @Test
    @DisplayName("기안자 박사원이 이실장의 대결자로 배정되어 있어도 자기 문서는 대결할 수 없다(NONE).")
    void drafterCannotProxyOwnDocument() {
        ApprovalLineSteps steps = leeOfficeHeadTurn();

        assertThat(steps.availabilityFor(DRAFTER_ID, List.of(DRAFTER_ID), DRAFTER_ID))
                .isEqualTo(ApprovalAvailability.NONE);
    }

    @Test
    @DisplayName("박부장이 대결로 승인한 칸은 실제 처리자로 박부장을 기억하고, 칸의 결재자는 이실장 그대로다.")
    void approvedStepRemembersActualApprover() {
        ApprovalLineStep current = ApprovalLineStep.restore(SECOND_SEAT, ApprovalLineStatus.CURRENT, ARRIVED_AT);
        ApprovalProcess parkProcess = new ApprovalProcess(PARK_PROXY_ID, ApprovalProcessType.PROXY, ARRIVED_AT, null,
                new ApproverSignature("박부장", "경영지원실", "부장", null));

        ApprovalLineStep approved = current.approve(parkProcess);

        assertThat(approved.isProcessedBy(PARK_PROXY_ID)).isTrue();
        assertThat(approved.isHeldBy(PARK_PROXY_ID)).isFalse();
        assertThat(approved.isHeldBy(LEE_OFFICE_HEAD_ID)).isTrue();
    }

    private ApprovalLineSteps leeOfficeHeadTurn() {
        return new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(FIRST_SEAT, ApprovalLineStatus.APPROVED, ARRIVED_AT),
                ApprovalLineStep.restore(SECOND_SEAT, ApprovalLineStatus.CURRENT, ARRIVED_AT)));
    }
}
