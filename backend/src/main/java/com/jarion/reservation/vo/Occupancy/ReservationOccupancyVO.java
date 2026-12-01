package com.jarion.reservation.vo.Occupancy;


import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ReservationOccupancyVO {
    private Long occupancyId;
    private Long boothId;
    private Long eventDayId;
    private Long userId;
    private LocalDate occupancyDate;
}
