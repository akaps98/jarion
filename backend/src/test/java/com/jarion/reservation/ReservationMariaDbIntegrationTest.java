package com.jarion.reservation;

import com.jarion.reservation.service.ReservationBoothService;
import com.jarion.reservation.service.ReservationEventService;
import com.jarion.reservation.service.ReservationService;
import com.jarion.reservation.vo.Event.ReservationEventCreateVO;
import com.jarion.reservation.vo.Event.ReservationEventDayVO;
import com.jarion.reservation.vo.ReservationReserveVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ReservationMariaDbIntegrationTest {
    @Autowired ReservationEventService eventService;
    @Autowired ReservationBoothService boothService;
    @Autowired ReservationService reservationService;
    @Autowired JdbcTemplate jdbc;

    @Test
    void createsEventAndReservationWithSlotsAndRejectsConflict() {
        Long photographer = jdbc.queryForObject("SELECT USER_ID FROM users WHERE USER_ROLE = 'PHOTO' ORDER BY USER_ID LIMIT 1", Long.class);
        Long cosplayer = jdbc.queryForObject("SELECT USER_ID FROM users WHERE USER_ROLE = 'USER' ORDER BY USER_ID LIMIT 1", Long.class);
        LocalDate date = LocalDate.now().plusDays(30);
        ReservationEventDayVO day = new ReservationEventDayVO();
        day.setEventDate(date);
        day.setOpenTime(LocalTime.of(10, 0));
        day.setCloseTime(LocalTime.of(18, 0));
        ReservationEventCreateVO event = new ReservationEventCreateVO();
        event.setEventName("Integration test");
        event.setLocation("Integration test");
        event.setBoothRows(1);
        event.setBoothCols(1);
        event.setDays(List.of(day));

        Long eventId = eventService.createEvent(event);
        assertEquals(1, eventService.getEventDetail(eventId).getDays().size());
        var booths = boothService.getEventBooths(eventId, date);
        assertEquals(1, booths.size());
        jdbc.update("INSERT INTO reservation_booth_occupancy (BOOTH_ID, USER_ID, OCCUPANCY_DATE, EVENT_DAY_ID) VALUES (?, ?, ?, ?)",
                booths.get(0).getBoothId(), photographer, date, day.getEventDayId());
        Long occupancyId = jdbc.queryForObject("SELECT OCCUPANCY_ID FROM reservation_booth_occupancy WHERE BOOTH_ID = ? AND OCCUPANCY_DATE = ?", Long.class, booths.get(0).getBoothId(), date);

        ReservationReserveVO request = new ReservationReserveVO();
        request.setOccupancyId(occupancyId);
        request.setStartTime(LocalDateTime.of(date, LocalTime.of(10, 0)));
        request.setEndTime(LocalDateTime.of(date, LocalTime.of(11, 0)));
        Long reservationId = reservationService.createReservation(request, cosplayer);
        assertNotNull(reservationId);
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM reservation_slot WHERE RESERVATION_ID = ?", Integer.class, reservationId));
        assertEquals(1, boothService.getEventBooths(eventId, date).get(0).getTimeTable().get(0).getReservations().size());

        ResponseStatusException conflict = assertThrows(ResponseStatusException.class,
                () -> reservationService.createReservation(request, cosplayer));
        assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM reservation_reserve WHERE OCCUPANCY_ID = ?", Integer.class, occupancyId));
    }
}
