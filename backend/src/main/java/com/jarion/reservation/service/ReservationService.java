package com.jarion.reservation.service;

import com.jarion.reservation.dao.ReservationDao;
import com.jarion.reservation.enums.ReservationStatus;
import com.jarion.reservation.utils.validator.ReservationReserveValidator;
import com.jarion.reservation.vo.ReservationReserveVO;
import com.jarion.reservation.vo.ReservationSearchVO;
import com.jarion.reservation.vo.Validate.ReservationValidateVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/*
사진사 점유와 코스어 촬영 예약
 */

@Service
public class ReservationService {
    private final ReservationDao                reservationDao;
    private final ReservationReserveValidator   reservationReserveValidator;

    public ReservationService(
            ReservationDao reservationDao,
            ReservationReserveValidator reservationReserveValidator) {
        this.reservationDao = reservationDao;
        this.reservationReserveValidator = reservationReserveValidator;
    }

    public List<ReservationReserveVO> selectAllReservationReserves(){
        return reservationDao.selectAllReservationReserves();
    }

    public List<ReservationReserveVO> selectAllReservationOfBooths(Long boothId){
        return reservationDao.selectAllReservationOfBooths(boothId);
    }

    public List<ReservationReserveVO> selectAllReservationOfBooths(Long boothId, LocalDate date){
        ReservationSearchVO reservationSearchVO = new ReservationSearchVO(boothId, date);
        return reservationDao.selectAllReservationOfBooths(reservationSearchVO);
    }

    /*
    코스어 예약 넣기
     */
    @Transactional
    public Long createReservation(ReservationReserveVO requestParam, Long loginUserId){

        //유효성 검증
        if(requestParam.getOccupancyId() == null){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "올바르지 않은 점유 Id입니다.");
        }

        //VO 넣기.
        ReservationReserveVO reservation = new ReservationReserveVO();
        reservation.setOccupancyId(requestParam.getOccupancyId());
        reservation.setUserId(loginUserId);
        reservation.setStartTime(requestParam.getStartTime());
        reservation.setEndTime(requestParam.getEndTime());
        reservation.setActivating(false);
        reservation.setStatus(ReservationStatus.PENDING);

        ReservationValidateVO validateVO = reservationDao.selectReservationTarget(
          reservation.getOccupancyId()
        );
        reservationReserveValidator.validate(validateVO, reservation);

        //예약 저장
        reservationDao.insertReservation(reservation);

        //30분 슬롯 저장.
        for(LocalDateTime slotStart = reservation.getStartTime();
            slotStart.isBefore(reservation.getEndTime());
            slotStart = slotStart.plusMinutes(30)){

            try{
                reservationDao.insertReservationSlot(
                        reservation.getReservationId(),
                        reservation.getOccupancyId(),
                        reservation.getUserId(),
                        slotStart
                );
            }
            catch(DuplicateKeyException e){
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "이미 예약된 시간입니다.",
                        e
                );
            }
        }

        return reservation.getReservationId();
    }
}
