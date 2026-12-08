package com.jarion.reservation.controller;


import com.jarion.reservation.service.ReservationEventService;
import com.jarion.reservation.service.ReservationBoothService;
import com.jarion.reservation.vo.Booth.ReservationBoothVO;
import com.jarion.reservation.vo.Event.ReservationEventVO;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;



/*
행사와 행사별 부스 조회
 */
@Slf4j
@RestController
@RequestMapping("/api/events")
public class EventController {

    private final ReservationEventService reservationEventService;
    private final ReservationBoothService reservationBoothService;

    public EventController(ReservationEventService reservationEventService, ReservationBoothService reservationBoothService) {
        this.reservationEventService = reservationEventService;
        this.reservationBoothService = reservationBoothService;
    }

    @GetMapping("")
    public ResponseEntity<?> getEvents() {
        List<ReservationEventVO> EventLists = reservationEventService.selectAllReservationEvent();
        return ResponseEntity.ok(EventLists);
    }

    @GetMapping("/{eventId}")
    public ResponseEntity<?> getEventById(@PathVariable("eventId") Long eventId){
        return ResponseEntity.ok(reservationEventService.getEventDetail(eventId));
    }

    //날짜 별 부스 점유 현황.
    @GetMapping("/{eventId}/booths")
    public ResponseEntity<?> getBoothById(@PathVariable("eventId") Long eventId, @RequestParam(required = false)@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date, HttpSession session){
        List<ReservationBoothVO> booths = reservationBoothService.getEventBooths(eventId, date);
        return ResponseEntity.ok(booths);
    }

}
