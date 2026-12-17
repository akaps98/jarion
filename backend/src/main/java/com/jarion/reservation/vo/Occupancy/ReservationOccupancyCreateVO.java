package com.jarion.reservation.vo.Occupancy;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReservationOccupancyCreateVO {
    @NotNull private Long boothId;
    @NotNull private Long eventDayId;
}
