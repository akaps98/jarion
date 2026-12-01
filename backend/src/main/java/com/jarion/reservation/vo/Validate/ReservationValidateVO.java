package com.jarion.reservation.vo.Validate;


import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class ReservationValidateVO {
    private Long occupancyId;
    private Long boothId;
    private Long eventId;

    private LocalDate occupancyDate;
    private LocalDate eventDate;
    private LocalTime openTime;
    private LocalTime closeTime;
}
