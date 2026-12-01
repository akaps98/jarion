package com.jarion.reservation.vo.Booth;


import com.jarion.reservation.vo.ReservationReserveVO;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;



@Getter
@Setter
public class ReservationTimeTableVO {
    private List<ReservationReserveVO> reservations;
    private LocalDate date;
}
