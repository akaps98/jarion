package com.jarion.reservation.controller;


import com.jarion.common.vo.UserVO;
import com.jarion.reservation.service.ReservationService;
import com.jarion.reservation.service.ReservationBoothService;
import com.jarion.reservation.vo.Booth.ReservationBoothVO;
import com.jarion.reservation.vo.Occupancy.MyOccupancyVO;
import com.jarion.reservation.vo.Occupancy.ReservationOccupancyCreateVO;
import com.jarion.reservation.vo.ReservationReserveVO;
import com.jarion.reservation.vo.Reserve.ReservationStatusUpdateVO;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;


/*
사진사 점유와 코스어 촬영 예약 관련
 */
@Slf4j
@RestController
@RequestMapping("/api/reservation")
public class ReservationController {
    private final ReservationService reservationService;
    private final ReservationBoothService reservationBoothService;

    public ReservationController(ReservationService reservationService, ReservationBoothService reservationBoothService){
        this.reservationService = reservationService;
        this.reservationBoothService = reservationBoothService;
    }

    @GetMapping("/allBooths")
    public ResponseEntity<?> selectAllReservationBooth(HttpSession session){

        if(session.getAttribute("loginUser") == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<ReservationBoothVO> allBooths = reservationBoothService.selectAllReservationBooths();

        if(allBooths.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(allBooths);
    }

    @GetMapping("/allReservations")
    public ResponseEntity<?> selectAllReservations(HttpSession session){
        if(session.getAttribute("loginUser") == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<ReservationReserveVO> allReservations = reservationService.selectAllReservationReserves();

        return ResponseEntity.ok(allReservations);
    }

    @GetMapping("/booths/{boothId}/reservations")
    public ResponseEntity<?> selectAllReservationsOfBooth(@PathVariable Long boothId, @RequestParam(required = false)@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date, HttpSession session){

        if(session.getAttribute("loginUser") == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<ReservationReserveVO> reservations = date == null
                ? reservationService.selectAllReservationOfBooths(boothId)
                : reservationService.selectAllReservationOfBooths(boothId, date);
        return ResponseEntity.ok(reservations);
    }

    @PostMapping("/reservations")
    public ResponseEntity<?> insertReservationOfOccupancy(@Valid @RequestBody ReservationReserveVO reservationReserveVO, HttpSession session){
        UserVO loginUser = (UserVO) session.getAttribute("loginUser");

        if(loginUser == null){
            return  ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        long reservationId = reservationService.createReservation(reservationReserveVO, Long.valueOf(loginUser.getUserId()));
        log.info("reservation.created reservationId={} occupancyId={}", reservationId, reservationReserveVO.getOccupancyId());
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationId);
    }

    @PostMapping("/occupancies")
    public ResponseEntity<?> bookingBoothOfEvent(@Valid @RequestBody ReservationOccupancyCreateVO reservationOccupancyCreateVO, @RequestParam(required = false)@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date, HttpSession session){
        UserVO loginUser = (UserVO) session.getAttribute("loginUser");

        if(loginUser == null){
            return  ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if(!"PHOTO".equals(loginUser.getUserRole())){
            return  ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        long userId = Long.valueOf(loginUser.getUserId());
        long occupancyId = reservationService.createOccupancy(reservationOccupancyCreateVO, userId);

        log.info("occupancy.created occupancyId={}", occupancyId);
        return ResponseEntity.status(HttpStatus.CREATED).body(occupancyId);
    }


    @GetMapping("/occupancies/me")
    public ResponseEntity<?> getMyOccupancies(HttpSession session){
        UserVO loginUser = (UserVO) session.getAttribute("loginUser");

        if(loginUser == null){
            return  ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if(!"PHOTO".equals(loginUser.getUserRole())){
            return  ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        Long userId = Long.valueOf(loginUser.getUserId());
        List<MyOccupancyVO> occupancies = reservationBoothService.getMyOccupancies(userId);

        return ResponseEntity.ok(occupancies);
    }


    @PatchMapping("/reservations/{reservationId}/status")
    public ResponseEntity<?> updateReservationStatus(
            @PathVariable Long reservationId,
            @Valid @RequestBody ReservationStatusUpdateVO request,
            HttpSession session
            ){
        UserVO loginUser = (UserVO) session.getAttribute("loginUser");

        if(loginUser == null){
            return  ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if(!"PHOTO".equals(loginUser.getUserRole())){
            return  ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        Long photographerId = Long.valueOf(loginUser.getUserId());

        reservationService.updateReservationStatus(
                reservationId,
                photographerId,
                request.getStatus()
        );

        log.info("reservation.statusChanged reservationId={} status={}", reservationId, request.getStatus());
        return ResponseEntity.noContent().build();
    }

}
