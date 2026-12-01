package com.jarion.reservation.vo.Booth;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ReservationBoothVO {
    private Long boothId;
    private Long eventId;
    private Integer positionRow;
    private Integer positionCol;
    private String boothName;

    //선택 날짜의 사진사.
    private Long occupancyId;
    private String userName;
    private boolean isUsable;
    private List<ReservationTimeTableVO> timeTable;
}
