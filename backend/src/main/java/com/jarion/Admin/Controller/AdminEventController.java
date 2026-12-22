package com.jarion.Admin.Controller;


import com.jarion.common.vo.UserVO;
import com.jarion.reservation.service.ReservationEventService;
import com.jarion.reservation.vo.Event.ReservationEventCreateVO;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;


/*
관리자 행사 등록, 관리.
 */
@Slf4j
@RestController
@RequestMapping("/api/admin")
public class AdminEventController {

    private final ReservationEventService reservationEventService;

    public AdminEventController(ReservationEventService reservationEventService) {
        this.reservationEventService = reservationEventService;
    }

    @PostMapping("/events")
    public ResponseEntity<?> createEvent(
            @Valid @RequestBody ReservationEventCreateVO requestParam,
            HttpSession session){
        UserVO loginUser = (UserVO) session.getAttribute("loginUser");
        if(loginUser == null){
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if(!"ADMIN".equals(loginUser.getUserRole())){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        Long eventId = reservationEventService.createEvent(requestParam);
        log.info("event.created eventId={}", eventId);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("eventId", eventId));
    }
}
