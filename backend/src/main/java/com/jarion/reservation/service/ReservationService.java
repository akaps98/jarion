package com.jarion.reservation.service;

import com.jarion.reservation.dao.ReservationBoothDao;
import com.jarion.reservation.dao.ReservationDao;
import com.jarion.reservation.enums.ReservationStatus;
import com.jarion.reservation.utils.validator.ReservationReserveValidator;
import com.jarion.reservation.vo.Booth.ReservationTimeTableVO;
import com.jarion.reservation.vo.Occupancy.ReservationOccupancyCreateVO;
import com.jarion.reservation.vo.Occupancy.ReservationOccupancyVO;
import com.jarion.reservation.vo.ReservationReserveVO;
import com.jarion.reservation.vo.ReservationSearchVO;
import com.jarion.reservation.vo.Validate.ReservationValidateVO;
import jakarta.validation.Valid;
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
    private final ReservationBoothDao           reservationBoothDao;

    public ReservationService(
            ReservationDao reservationDao,
            ReservationReserveValidator reservationReserveValidator,
            ReservationBoothDao reservationboothDao) {
        this.reservationDao = reservationDao;
        this.reservationReserveValidator = reservationReserveValidator;
        this.reservationBoothDao = reservationboothDao;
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


    @Transactional
    public long createOccupancy(@Valid ReservationOccupancyCreateVO reservationOccupancyCreateVO, long userId) {
        //받은 Occupancy에서 boothId인지. 또 eventDayId가 유효한지만 검사.
        LocalDate occupanyDate = reservationBoothDao.selectOccupancyDate(reservationOccupancyCreateVO);


        //0. occupanyDate가 없을 때.
        if(occupanyDate == null){
            throw new ResponseStatusException(
              HttpStatus.NOT_FOUND,
              "부스와 운영일 정보를 찾을 수 없습니다."
            );
        }
        if(occupanyDate.isBefore(LocalDate.now())){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "지난 운영일에는 부스를 점유할 수 없습니다."
            );
        }


        ReservationOccupancyVO occupancyVO = new ReservationOccupancyVO();
        occupancyVO.setUserId(userId);
        occupancyVO.setOccupancyDate(occupanyDate);
        occupancyVO.setBoothId(reservationOccupancyCreateVO.getBoothId());
        occupancyVO.setEventDayId(reservationOccupancyCreateVO.getEventDayId());

        try{
            reservationBoothDao.insertOccupancy(occupancyVO);
        } catch(DuplicateKeyException e){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "이미 점유된 부스이거나 해당 날짜에 점유된 부스가 있습니다.",
                    e
            );
        }

        return occupancyVO.getOccupancyId();
    }

    @Transactional
    public void updateReservationStatus(
            Long reservationId,
            Long photographerId,
            ReservationStatus status
    ){
        if(status != ReservationStatus.ACCEPTED && status != ReservationStatus.REJECTED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "수락 또는 거절 상태만 선택할 수 있습니다."
            );
        }
            int updatedRows = reservationDao.updateReservationStatus(reservationId, photographerId, status);


            // 예약이 없거나. 본인 부스가 아니거나, 이미 처리된 경우
            if(updatedRows == 0){
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "처리할 수 없는 예약입니다."
                );
            }

            if(status == ReservationStatus.REJECTED) {
                reservationDao.deleteReservationSlots(reservationId);
            }
    }
}
