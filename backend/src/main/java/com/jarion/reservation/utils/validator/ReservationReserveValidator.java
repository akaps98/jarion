package com.jarion.reservation.utils.validator;


import com.jarion.reservation.dao.ReservationDao;
import com.jarion.reservation.vo.ReservationReserveVO;
import com.jarion.reservation.vo.Validate.ReservationValidateVO;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;

@Component
public class ReservationReserveValidator {

    private final ReservationDao reservationDao;

    public ReservationReserveValidator(ReservationDao reservationDao) {
        this.reservationDao = reservationDao;
    }

    public void validate(ReservationValidateVO reservationValidateVO, @NonNull ReservationReserveVO reservationReserveVO) {
        //0. 규격에 맞는 시간 검증.
        validateReservationTime(reservationReserveVO.getStartTime(), reservationReserveVO.getEndTime());

        //1. 유효한 행사인지
        validateEvent(reservationValidateVO);

        //2. 시간이 현재보다 미래의 시간인지 And 행사 날짜에 맞는 날인지.
        validateTime(reservationReserveVO.getStartTime(), reservationReserveVO.getEndTime(), reservationValidateVO);

        //3. 예약 시간이 가능한 시간인지.(이미 점유되지 않았는지.)
        // PENDING 또는 ACCEPTED 예약이 차지한 시간은 새로 신청할 수 없다.
        validateAvailability(reservationReserveVO.getOccupancyId(),reservationReserveVO.getUserId(), reservationReserveVO.getStartTime(), reservationReserveVO.getEndTime());
    }

    private void validateReservationTime(LocalDateTime startTime, LocalDateTime endTime){
        if (startTime == null || endTime == null){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "시간 시간, 종료 시간 중 1개 이상이 없습니다. ");
        }

        if((startTime.getMinute() != 0 && startTime.getMinute() != 30 ||
                startTime.getSecond() != 0
            || startTime.getNano() != 0)){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "예약은 정각 또는 30분에 시작해야 합니다.");
        }

        Duration duration = Duration.between(startTime, endTime);

        if (!duration.equals(Duration.ofMinutes(30)) &&
        !duration.equals(Duration.ofMinutes(60))){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "촬영 시간은 30분 또는 60분이어야 합니다.");
        }
    }
    private void validateEvent(ReservationValidateVO reservationValidateVO) {
        if(reservationValidateVO == null){
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "예약할 수 있는 부스 점유 정보를 찾을 수 없습니다."
            );
        }

        if(!reservationValidateVO.getOccupancyDate().equals(reservationValidateVO.getEventDate())){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "부스 점유 날짜와 행사 운영일이 일치하지 않습니다."
            );
        }
    }

    private void validateTime(LocalDateTime startTime, LocalDateTime endTime, ReservationValidateVO reservationValidateVO) {
        //1. 시간이 현재보다 미래의 시간인지
        if(!startTime.isAfter(LocalDateTime.now())){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "예약 시작 시간은 현재보다 미래여야 합니다.");
        }

        LocalDateTime opensAt = reservationValidateVO.getEventDate().atTime(reservationValidateVO.getOpenTime());
        LocalDateTime closesAt = reservationValidateVO.getEventDate().atTime(reservationValidateVO.getCloseTime());

        //2. 행사 날짜에 맞는 날인지
        if(startTime.isBefore(opensAt) || endTime.isAfter(closesAt)){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "예약 시간은 행사 운영 시간 안에 있어야 합니다."
            );
        }
    }

    private void validateAvailability(Long occupancyId, Long userId, LocalDateTime startTime, LocalDateTime endTime) {
        for(LocalDateTime slotStart = startTime; slotStart.isBefore(endTime); slotStart = slotStart.plusMinutes(30)){
            int count = reservationDao.countConflictingSlots(occupancyId, userId, slotStart);

            if(count > 0){
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "이미 예약된 시간입니다."
                );
            }
        }

    }

}
