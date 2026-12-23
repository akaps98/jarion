package com.jarion.reservation;

import com.jarion.reservation.dao.ReservationDao;
import com.jarion.reservation.service.ReservationEventService;
import com.jarion.reservation.service.ReservationService;
import com.jarion.reservation.utils.validator.ReservationReserveValidator;
import com.jarion.reservation.vo.ReservationReserveVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;

/**
 * 테스트 전용 MariaDB에 30일 뒤 일정이 비어 있는 PHOTO 1명, USER 2명이 필요하다.
 * 기존 사용자 정보는 변경하지 않고 테스트마다 새 행사와 부스를 생성한다.
 */
@SpringBootTest
@Execution(ExecutionMode.SAME_THREAD)
class ReservationConcurrencyIntegrationTest {
    @Autowired ReservationService reservations;
    @Autowired ReservationEventService events;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transactions;
    @MockitoSpyBean ReservationReserveValidator validator;
    @MockitoSpyBean ReservationDao dao;
    private ReservationTestFixture fixture;

    // 테스트 전체를 트랜잭션으로 감싸면 서비스의 커밋/롤백 경계를 확인할 수 없다.
    @BeforeEach
    void setUp() {
        fixture = transactions.execute(status -> ReservationTestFixture.create(jdbc, events));
    }

    @AfterEach
    void tearDown() {
        if (fixture != null) {
            transactions.executeWithoutResult(status -> fixture.cleanUp(jdbc));
        }
    }

    @Test
    void onlyOneReservationWinsTheSameTime() throws Exception {
        var results = race(fixture.request(13, 0, 60), fixture.request(13, 0, 60), false);
        var winners = results.stream().filter(r -> r.id() != null).toList();
        assertEquals(1, winners.size());
        var winner = winners.getFirst();
        var loser = results.stream().filter(r -> r.id() == null).findFirst().orElseThrow();
        assertDuplicate(loser);
        assertCounts(1, 2);
        assertSaved(winner, 13, 0, 2);
    }

    @Test
    void laterSlotConflictRollsBackReservationAndEarlierSlot() throws Exception {
        var firstSlot = fixture.date().atTime(13, 0);
        var insertedId = new AtomicReference<Long>();
        // 실제 INSERT가 성공한 뒤에만 기록한다. 예외를 테스트에서 만들어 던지지 않는다.
        doAnswer(call -> {
            int rows = (int) call.callRealMethod();
            assertEquals(1, rows);
            insertedId.set(call.getArgument(0));
            return rows;
        }).when(dao).insertReservationSlot(anyLong(), eq(fixture.occupancyId()), eq(fixture.userB()), eq(firstSlot));

        var results = race(fixture.request(13, 30, 30), fixture.request(13, 0, 60), true);
        assertDuplicate(results.get(1));
        assertNotNull(insertedId.get(), "B의 13시 슬롯 INSERT가 성공해야 롤백을 검증할 수 있습니다.");
        verify(dao).insertReservationSlot(insertedId.get(), fixture.occupancyId(), fixture.userB(),
                firstSlot.plusMinutes(30));
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM reservation_reserve WHERE RESERVATION_ID = ?", Integer.class, insertedId.get()));
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM reservation_slot WHERE RESERVATION_ID = ?", Integer.class, insertedId.get()));
        assertCounts(1, 1);
        assertSaved(results.get(0), 13, 30, 1);
    }

    @Test
    void adjacentReservationsBothCommit() throws Exception {
        var results = race(fixture.request(13, 0, 60), fixture.request(14, 0, 60), false);
        assertCounts(2, 4);
        assertSaved(results.get(0), 13, 0, 2);
        assertSaved(results.get(1), 14, 0, 2);
    }

    private List<Outcome> race(ReservationReserveVO a, ReservationReserveVO b, boolean aCommitsFirst)
            throws Exception {
        var validated = new CyclicBarrier(2);
        var aFinished = new CountDownLatch(1);
        doAnswer(call -> {
            call.callRealMethod();
            ReservationReserveVO request = call.getArgument(1);
            validated.await(10, TimeUnit.SECONDS);
            if (aCommitsFirst && request.getUserId() == fixture.userB()) {
                assertTrue(aFinished.await(10, TimeUnit.SECONDS), "A의 커밋 대기 시간 초과");
            }
            return null;
        }).when(validator).validate(any(), any());

        try (var executor = Executors.newSingleThreadExecutor()) {
            var pendingB = executor.submit(() -> reserve(b, fixture.userB()));
            Outcome resultA;
            try {
                resultA = reserve(a, fixture.userA());
            } finally {
                // Spring 트랜잭션 프록시가 반환한 이후에만 B의 저장을 허용한다.
                aFinished.countDown();
            }
            return List.of(resultA, pendingB.get(15, TimeUnit.SECONDS));
        }
    }

    private record Outcome(long userId, Long id, ResponseStatusException failure) {}

    private Outcome reserve(ReservationReserveVO request, long userId) {
        try {
            return new Outcome(userId, reservations.createReservation(request, userId), null);
        } catch (ResponseStatusException error) {
            return new Outcome(userId, null, error);
        }
    }

    private void assertDuplicate(Outcome result) {
        assertNotNull(result.failure());
        assertEquals(HttpStatus.CONFLICT, result.failure().getStatusCode());
        assertInstanceOf(DuplicateKeyException.class, result.failure().getCause());
    }

    private void assertCounts(int reservationCount, int slotCount) {
        assertEquals(reservationCount, jdbc.queryForObject(
                "SELECT COUNT(*) FROM reservation_reserve WHERE OCCUPANCY_ID = ?", Integer.class, fixture.occupancyId()));
        assertEquals(slotCount, jdbc.queryForObject(
                "SELECT COUNT(*) FROM reservation_slot WHERE OCCUPANCY_ID = ?", Integer.class, fixture.occupancyId()));
    }

    private void assertSaved(Outcome result, int hour, int minute, int slots) {
        assertNull(result.failure());
        assertNotNull(result.id());
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM reservation_reserve
                WHERE RESERVATION_ID = ? AND OCCUPANCY_ID = ? AND USER_ID = ?
                """, Integer.class, result.id(), fixture.occupancyId(), result.userId()));
        var actual = jdbc.queryForList("""
                SELECT SLOT_START FROM reservation_slot
                WHERE RESERVATION_ID = ? AND OCCUPANCY_ID = ? AND USER_ID = ? ORDER BY SLOT_START
                """, LocalDateTime.class, result.id(), fixture.occupancyId(), result.userId());
        var start = fixture.date().atTime(hour, minute);
        assertEquals(slots == 1 ? List.of(start) : List.of(start, start.plusMinutes(30)), actual);
    }
}
