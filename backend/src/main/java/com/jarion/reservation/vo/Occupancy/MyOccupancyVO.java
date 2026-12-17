package com.jarion.reservation.vo.Occupancy;


import com.jarion.reservation.vo.ReservationReserveVO;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class MyOccupancyVO {
    @NotNull private Long occupancyId;

    @NotNull private Long eventId;
    @NotNull private String eventName;

    @NotNull private Long boothId;
    @NotNull private String boothName;

    private LocalDate occupancyDate;
    private List<ReservationReserveVO> reservations;
}
