package com.jarion.reservation.vo.Reserve;


import com.jarion.reservation.enums.ReservationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReservationStatusUpdateVO {
    @NotNull
    private ReservationStatus status;
}
