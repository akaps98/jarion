package com.jarion.reservation.service;


import com.jarion.reservation.dao.ReservationDao;
import com.jarion.reservation.enums.ReservationStatus;
import com.jarion.reservation.utils.validator.ReservationEventValidator;
import com.jarion.reservation.utils.validator.ReservationReserveValidator;
import com.jarion.reservation.vo.ReservationReserveVO;
import com.jarion.reservation.vo.ReservationSearchVO;
import com.jarion.reservation.vo.Booth.ReservationBoothVO;
import com.jarion.reservation.vo.Booth.ReservationTimeTableVO;
import com.jarion.reservation.vo.Event.ReservationEventCreateVO;
import com.jarion.reservation.vo.Event.ReservationEventDayVO;
import com.jarion.reservation.vo.Event.ReservationEventDetailVO;
import com.jarion.reservation.vo.Event.ReservationEventVO;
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
    private final ReservationEventValidator     reservationEventValidator;
    private final ReservationReserveValidator   reservationReserveValidator;

    public ReservationService(
            ReservationDao reservationDao,
            ReservationEventValidator reservationEventValidator,
            ReservationReserveValidator reservationReserveValidator) {
        this.reservationDao = reservationDao;
        this.reservationEventValidator = reservationEventValidator;
        this.reservationReserveValidator = reservationReserveValidator;
    }


    public List<ReservationBoothVO> selectAllReservationBooths(){
        return reservationDao.selectAllReservationBooths();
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

    @Transactional
    public Long createEvent(ReservationEventCreateVO requestParam){
        // 0. 행사 검증
        reservationEventValidator.validate(requestParam);

        // 1. 행사 등록
        ReservationEventVO event = new ReservationEventVO();
        event.setEventName(requestParam.getEventName());
        event.setLocation(requestParam.getLocation());

        reservationDao.insertEvent(event);

        Long eventId = event.getEventId();

        // 2. 운영일 등록.
        for(ReservationEventDayVO day : requestParam.getDays()){
            day.setEventId(eventId);
            reservationDao.insertEventDay(day);
        }

        // 3. 부스 주입.
        for(int row = 1; row <= requestParam.getBoothRows(); row++){
            for(int col = 1; col <= requestParam.getBoothCols(); col++){
                ReservationBoothVO booth = new ReservationBoothVO();
                booth.setEventId(eventId);
                booth.setPositionRow(row);
                booth.setPositionCol(col);
                booth.setBoothName(row + "-" + col);

                reservationDao.insertBooth(booth);
            }
        }

        return eventId;
    }

    public List<ReservationEventVO> selectAllReservationEvent() {
        return reservationDao.selectAllReservationEvent();
    }

    public ReservationEventDetailVO getEventDetail(Long eventId){
        ReservationEventVO event = reservationDao.selectEventById(eventId);

        if(event == null){
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "행사를 찾을 수 없습니다."
            );
        }
        List<ReservationEventDayVO> days = reservationDao.selectEventDays(eventId);

        ReservationEventDetailVO detail = new ReservationEventDetailVO();
        detail.setEventId(event.getEventId());
        detail.setEventName(event.getEventName());
        detail.setLocation(event.getLocation());
        detail.setDays(days);
        return detail;
    }

    public List<ReservationEventDayVO> getEventDays(Long eventId){
        return reservationDao.selectEventDays(eventId);
    }

    /*
    (특정 행사, 특정 날짜)의 모든 부스 정보 조회.
     */
    public List<ReservationBoothVO> getEventBooths(Long eventId, LocalDate date){
        List<ReservationBoothVO> eventBooths = reservationDao.selectEventBoothsOfDays(eventId, date);

        for(ReservationBoothVO booth : eventBooths){
            Long occupancyId = booth.getOccupancyId();

            //1. Usable 체크 -> 지금 예약 가능한지. 아닌지.
            //2. TimeTable 주입.

            ReservationTimeTableVO timeTable = new ReservationTimeTableVO();
            timeTable.setDate(date);

            if(occupancyId == null){
                timeTable.setReservations(List.of());
            }
            else{
                booth.setUsable(true);
                List<ReservationReserveVO> OccupancyReservations = reservationDao.selectReservationOfOccupancy(occupancyId);
                timeTable.setReservations(OccupancyReservations);
            }

            booth.setTimeTable(List.of(timeTable));
        }

        return eventBooths;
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
