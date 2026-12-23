package com.jarion.reservation;

import com.jarion.reservation.service.ReservationEventService;
import com.jarion.reservation.vo.Event.ReservationEventCreateVO;
import com.jarion.reservation.vo.Event.ReservationEventDayVO;
import com.jarion.reservation.vo.ReservationReserveVO;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

record ReservationTestFixture(long eventId, long occupancyId, long userA, long userB, LocalDate date) {

    // 준비 트랜잭션을 커밋한 뒤 두 작업 스레드에서 같은 점유를 조회한다.
    static ReservationTestFixture create(JdbcTemplate jdbc, ReservationEventService events) {
        LocalDate date = LocalDate.now().plusDays(30);
        List<Long> users = jdbc.queryForList("""
                SELECT USER_ID FROM users
                WHERE USER_ROLE = 'USER'
                  AND NOT EXISTS (SELECT 1 FROM reservation_slot s
                                  WHERE s.USER_ID = users.USER_ID AND s.SLOT_START >= ? AND s.SLOT_START < ?)
                ORDER BY USER_ID LIMIT 2
                """, Long.class, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
        if (users.size() < 2) {
            throw new IllegalStateException("테스트 DB에 해당 날짜 예약이 없는 USER 두 명이 필요합니다.");
        }
        Long photographer = jdbc.queryForObject("""
                SELECT USER_ID FROM users
                WHERE USER_ROLE = 'PHOTO'
                  AND NOT EXISTS (SELECT 1 FROM reservation_booth_occupancy o
                                  WHERE o.USER_ID = users.USER_ID AND o.OCCUPANCY_DATE = ?)
                ORDER BY USER_ID LIMIT 1
                """, Long.class, date);

        var day = new ReservationEventDayVO();
        day.setEventDate(date);
        day.setOpenTime(LocalTime.of(10, 0));
        day.setCloseTime(LocalTime.of(18, 0));
        var event = new ReservationEventCreateVO();
        event.setEventName("Concurrency-" + UUID.randomUUID().toString().substring(0, 8));
        event.setLocation("Integration test");
        event.setBoothRows(1);
        event.setBoothCols(1);
        event.setDays(List.of(day));
        long eventId = events.createEvent(event);
        long boothId = jdbc.queryForObject(
                "SELECT BOOTH_ID FROM reservation_booth WHERE EVENT_ID = ?", Long.class, eventId);
        jdbc.update("""
                INSERT INTO reservation_booth_occupancy (BOOTH_ID, USER_ID, OCCUPANCY_DATE, EVENT_DAY_ID)
                VALUES (?, ?, ?, ?)
                """, boothId, photographer, date, day.getEventDayId());
        long occupancyId = jdbc.queryForObject(
                "SELECT OCCUPANCY_ID FROM reservation_booth_occupancy WHERE BOOTH_ID = ?", Long.class, boothId);
        return new ReservationTestFixture(eventId, occupancyId, users.get(0), users.get(1), date);
    }

    ReservationReserveVO request(int hour, int minute, int durationMinutes) {
        var request = new ReservationReserveVO();
        request.setOccupancyId(occupancyId);
        request.setStartTime(date.atTime(hour, minute));
        request.setEndTime(request.getStartTime().plusMinutes(durationMinutes));
        return request;
    }

    void cleanUp(JdbcTemplate jdbc) {
        jdbc.update("DELETE FROM reservation_slot WHERE OCCUPANCY_ID = ?", occupancyId);
        jdbc.update("DELETE FROM reservation_reserve WHERE OCCUPANCY_ID = ?", occupancyId);
        jdbc.update("DELETE FROM reservation_booth_occupancy WHERE OCCUPANCY_ID = ?", occupancyId);
        jdbc.update("DELETE FROM reservation_booth WHERE EVENT_ID = ?", eventId);
        jdbc.update("DELETE FROM reservation_event_day WHERE EVENT_ID = ?", eventId);
        jdbc.update("DELETE FROM reservation_event WHERE EVENT_ID = ?", eventId);
    }
}
