package com.groupware.organization;

import com.groupware.account.WithRegularAccount;
import com.groupware.common.CurrentAccountProvider;
import com.groupware.organization.OrganizationFixture.FixtureDepartment;
import com.groupware.organization.OrganizationFixture.FixtureGrade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@WithRegularAccount
class OrganizationQueryServiceTest {

    // 개발 DB의 회사 개설일과 상관없이 회사 이력보다 확실히 뒤인 미래 날짜를 쓴다.
    // 개편 행의 '시행일 ≥ 생성일' 검사도 생성일을 꾸미지 않고 통과한다.
    private static final LocalDate START_DATE = LocalDate.of(2030, 1, 1);
    private static final LocalDate BASE_DATE = LocalDate.of(2030, 1, 15);
    private static final LocalDateTime BASE_TIME = BASE_DATE.atTime(9, 0);
    private static final LocalDate RETURN_DATE = LocalDate.of(2030, 2, 1);

    @Autowired
    private OrganizationQueryService organizationQueryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CurrentAccountProvider currentAccountProvider;

    @Autowired
    private Clock clock;

    private OrganizationFixture fixture;
    private FixtureDepartment division;
    private FixtureDepartment office;
    private FixtureDepartment team;
    private FixtureGrade grade;
    private String gradeName;

    private long teamHead;            // 팀장: 기준일에 휴직 시작
    private long teamDeputyHead;      // 부팀장: 기준일에 부팀장 시작
    private long dutyEndedEmployee;   // 직책이 기준일에 끝남
    private long noDutyEmployee;      // 직책 없음
    private long terminatedEmployee;  // 퇴사일이 기준일
    private long officeHead;          // 실장: 기준일에 복직
    private long divisionHead;        // 본부장
    private long firstActing;         // 직무대리 1순위
    private long secondActing;        // 직무대리 2순위, 휴직 중

    @BeforeEach
    void setUp() {
        fixture = OrganizationFixture.prepare(
                jdbcTemplate, currentAccountProvider.currentAccountId(), clock, START_DATE, BASE_DATE);
        grade = fixture.grade();
        gradeName = grade.name();

        division = fixture.department("본부", DepartmentType.DIVISION, fixture.companyId());
        office = fixture.department("실", DepartmentType.OFFICE, division.id());
        team = fixture.department("팀", DepartmentType.TEAM, office.id());

        teamHead = fixture.employee("팀장A", team.id(), grade.id());
        fixture.duty(teamHead, team.id(), DutyType.HEAD, START_DATE, null);
        fixture.absence(teamHead, BASE_DATE, RETURN_DATE);

        teamDeputyHead = fixture.employee("부팀장B", team.id(), grade.id());
        fixture.duty(teamDeputyHead, team.id(), DutyType.DEPUTY_HEAD, BASE_DATE, null);

        long documentHandler = fixture.employee("문서담당C", team.id(), grade.id());
        fixture.duty(documentHandler, team.id(), DutyType.DOCUMENT_HANDLER, START_DATE, null);

        dutyEndedEmployee = fixture.employee("사원E", team.id(), grade.id());
        fixture.duty(dutyEndedEmployee, team.id(), DutyType.DOCUMENT_HANDLER, START_DATE, BASE_DATE);

        noDutyEmployee = fixture.employee("사원F", team.id(), grade.id());
        terminatedEmployee = fixture.employee("사원J", team.id(), grade.id(), BASE_DATE);

        officeHead = fixture.employee("실장H", office.id(), grade.id());
        fixture.duty(officeHead, office.id(), DutyType.HEAD, START_DATE, null);
        fixture.absence(officeHead, LocalDate.of(2030, 1, 2), BASE_DATE);

        divisionHead = fixture.employee("본부장I", division.id(), grade.id());
        fixture.duty(divisionHead, division.id(), DutyType.HEAD, START_DATE, null);

        LocalDateTime assignedAt = LocalDate.of(2030, 1, 5).atTime(9, 0);
        firstActing = fixture.employee("직무대리K", team.id(), grade.id());
        fixture.acting(team.id(), firstActing, 1, assignedAt, null);
        secondActing = fixture.employee("직무대리M", team.id(), grade.id());
        fixture.acting(team.id(), secondActing, 2, assignedAt, null);
        fixture.absence(secondActing, LocalDate.of(2030, 1, 10), RETURN_DATE);
        long canceledActing = fixture.employee("직무대리L", team.id(), grade.id());
        fixture.acting(team.id(), canceledActing, 3, assignedAt, BASE_TIME);
    }

    @Test
    @DisplayName("기준일의 소속 부서, 부서 이름, 부서 종류, 직급 이름, 직책을 돌려준다")
    void findsAffiliationOnBaseDate() {
        EmployeeAffiliation affiliation = organizationQueryService.findAffiliation(teamHead, BASE_DATE).orElseThrow();

        assertThat(affiliation.employeeName()).isEqualTo("팀장A");
        assertThat(affiliation.departmentId()).isEqualTo(team.id());
        assertThat(affiliation.departmentName()).isEqualTo(team.name());
        assertThat(affiliation.departmentType()).isEqualTo(DepartmentType.TEAM);
        assertThat(affiliation.gradeName()).isEqualTo(gradeName);
        assertThat(affiliation.dutyType()).isEqualTo(DutyType.HEAD);
    }

    @Test
    @DisplayName("직책 종료일이 기준일이면 그 직책은 끝난 것으로 보고 직책을 null로 돌려준다")
    void dutyEndingOnBaseDateIsExcluded() {
        EmployeeAffiliation affiliation = organizationQueryService.findAffiliation(dutyEndedEmployee, BASE_DATE).orElseThrow();

        assertThat(affiliation.departmentId()).isEqualTo(team.id());
        assertThat(affiliation.dutyType()).isNull();
    }

    @Test
    @DisplayName("직책이 없는 사원도 조회되고 직책은 null이다")
    void employeeWithoutDutyIsFound() {
        EmployeeAffiliation affiliation = organizationQueryService.findAffiliation(noDutyEmployee, BASE_DATE).orElseThrow();

        assertThat(affiliation.departmentId()).isEqualTo(team.id());
        assertThat(affiliation.dutyType()).isNull();
    }

    @Test
    @DisplayName("퇴사일 당일까지는 조회되고 다음 날부터는 조회되지 않는다")
    void terminationDateIsLastWorkingDay() {
        assertThat(organizationQueryService.findAffiliation(terminatedEmployee, BASE_DATE)).isPresent();
        assertThat(organizationQueryService.findAffiliation(terminatedEmployee, BASE_DATE.plusDays(1))).isEmpty();
    }

    @Test
    @DisplayName("출발 부서부터 회사까지 상위 부서를 depth 순서로 돌려준다")
    void findsDepartmentChainUpToCompany() {
        List<ChainDepartment> chain = organizationQueryService.findDepartmentChain(team.id(), BASE_DATE);

        assertThat(chain)
                .extracting(
                        department -> department.departmentId(),
                        department -> department.departmentType(),
                        department -> department.depth())
                .containsExactly(
                        tuple(team.id(), DepartmentType.TEAM, 0),
                        tuple(office.id(), DepartmentType.OFFICE, 1),
                        tuple(division.id(), DepartmentType.DIVISION, 2),
                        tuple(fixture.companyId(), DepartmentType.COMPANY, 3));
    }

    @Test
    @DisplayName("기준일의 부서 이름을 돌려주고, 이름이 바뀐 날부터는 새 이름을 돌려준다")
    void findsDepartmentNameOnBaseDate() {
        LocalDate renamedDate = BASE_DATE.plusDays(1);
        String renamedName = team.name() + " 새이름";
        renameTeam(team.id(), renamedDate, renamedName);

        assertThat(organizationQueryService.findDepartmentName(team.id(), BASE_DATE)).contains(team.name());
        assertThat(organizationQueryService.findDepartmentName(team.id(), renamedDate)).contains(renamedName);
    }

    @Test
    @DisplayName("기준일에 부서 이력이 없으면 빈 값을 돌려준다")
    void returnsEmptyDepartmentNameBeforeHistoryStarts() {
        assertThat(organizationQueryService.findDepartmentName(team.id(), START_DATE.minusDays(1))).isEmpty();
    }

    @Test
    @DisplayName("부서장과 부부서장만 휴직 여부와 함께 돌려주고, 시작일은 포함하고 복직일은 포함하지 않는다")
    void findsSeatHoldersWithLeaveStatus() {
        List<SeatHolder> seatHolders = organizationQueryService.findSeatHolders(
                List.of(team.id(), office.id(), division.id()), BASE_DATE);

        assertThat(seatHolders)
                .extracting(
                        holder -> holder.departmentId(),
                        holder -> holder.dutyType(),
                        holder -> holder.employeeId(),
                        holder -> holder.onLeave())
                .containsExactlyInAnyOrder(
                        tuple(team.id(), DutyType.HEAD, teamHead, true),
                        tuple(team.id(), DutyType.DEPUTY_HEAD, teamDeputyHead, false),
                        tuple(office.id(), DutyType.HEAD, officeHead, false),
                        tuple(division.id(), DutyType.HEAD, divisionHead, false));
    }

    @Test
    @DisplayName("부서 목록이 비면 매퍼를 부르지 않고 빈 목록을 돌려준다")
    void returnsEmptyListForEmptyDepartmentIds() {
        assertThat(organizationQueryService.findSeatHolders(List.of(), BASE_DATE)).isEmpty();
        assertThat(organizationQueryService.findActingEmployees(List.of(), BASE_TIME, BASE_DATE)).isEmpty();
    }

    @Test
    @DisplayName("기준 시각에 유효한 직무대리를 순위 순서로 휴직 여부와 함께 돌려주고, 기준 시각에 취소된 지정은 뺀다")
    void findsActingEmployeesInPriorityOrder() {
        List<ActingEmployee> actingEmployees = organizationQueryService.findActingEmployees(
                List.of(team.id()), BASE_TIME, BASE_DATE);

        assertThat(actingEmployees)
                .extracting(
                        acting -> acting.departmentId(),
                        acting -> acting.priority(),
                        acting -> acting.actingEmployeeId(),
                        acting -> acting.onLeave())
                .containsExactly(
                        tuple(team.id(), 1, firstActing, false),
                        tuple(team.id(), 2, secondActing, true));
    }

    @Test
    @DisplayName("기준 시각에 유효한 대결 배정의 대결자를 모두 돌려주고, 시작 전·끝난 배정과 기준 시각에 취소된 배정은 뺀다")
    void findsProxyEmployeesValidAtBaseTime() {
        long validProxy = fixture.employee("대결자N", office.id(), grade.id());
        long proxyStartingNow = fixture.employee("대결자O", office.id(), grade.id());
        long notStartedProxy = fixture.employee("대결자P", office.id(), grade.id());
        long endedProxy = fixture.employee("대결자Q", office.id(), grade.id());
        long canceledProxy = fixture.employee("대결자R", office.id(), grade.id());
        fixture.proxy(officeHead, validProxy, BASE_TIME.minusDays(1), BASE_TIME.plusDays(1), null);
        fixture.proxy(officeHead, proxyStartingNow, BASE_TIME, BASE_TIME.plusDays(1), null);
        fixture.proxy(officeHead, notStartedProxy, BASE_TIME.plusHours(1), BASE_TIME.plusDays(1), null);
        fixture.proxy(officeHead, endedProxy, BASE_TIME.minusDays(2), BASE_TIME, null);
        fixture.proxy(officeHead, canceledProxy, BASE_TIME.minusDays(1), BASE_TIME.plusDays(1), BASE_TIME);

        List<Long> proxyEmployeeIds = organizationQueryService.findProxyEmployeeIds(officeHead, BASE_TIME);

        assertThat(proxyEmployeeIds).containsExactly(validProxy, proxyStartingNow);
    }

    @Test
    @DisplayName("사원 id 목록으로 사원 이름을 한 번에 찾는다")
    void findsEmployeeNames() {
        List<EmployeeName> names = organizationQueryService.findEmployeeNames(List.of(officeHead, teamHead));

        assertThat(names)
                .extracting(name -> name.employeeId(), name -> name.employeeName())
                .containsExactlyInAnyOrder(tuple(teamHead, "팀장A"), tuple(officeHead, "실장H"));
    }

    @Test
    @DisplayName("사원 id 목록이 비면 매퍼를 부르지 않고 빈 목록을 돌려준다")
    void returnsEmptyListForEmptyEmployeeIds() {
        assertThat(organizationQueryService.findEmployeeNames(List.of())).isEmpty();
    }

    private void renameTeam(long teamId, LocalDate renamedDate, String renamedName) {
        Map<String, Object> current = jdbcTemplate.queryForMap("""
                SELECT parent_department_id, reorganization_id
                FROM   department_history
                WHERE  department_id = ? AND end_date IS NULL
                """, teamId);
        jdbcTemplate.update("UPDATE department_history SET end_date = ? WHERE department_id = ? AND end_date IS NULL",
                renamedDate, teamId);
        jdbcTemplate.update("""
                INSERT INTO department_history (department_id, start_date, department_name, parent_department_id,
                                                department_type, reorganization_id, created_at, created_by)
                VALUES (?, ?, ?, ?, 'TEAM', ?, ?, ?)
                """, teamId, renamedDate, renamedName, current.get("parent_department_id"),
                current.get("reorganization_id"), LocalDateTime.now(clock), currentAccountProvider.currentAccountId());
    }
}
