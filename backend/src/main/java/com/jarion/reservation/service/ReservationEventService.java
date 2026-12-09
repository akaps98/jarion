package com.jarion.reservation.service;

import com.jarion.reservation.dao.ReservationBoothDao;
import com.jarion.reservation.dao.ReservationEventDao;
import com.jarion.reservation.utils.validator.ReservationEventValidator;
import com.jarion.reservation.vo.Booth.ReservationBoothVO;
import com.jarion.reservation.vo.Event.ReservationEventCreateVO;
import com.jarion.reservation.vo.Event.ReservationEventDayVO;
import com.jarion.reservation.vo.Event.ReservationEventDetailVO;
import com.jarion.reservation.vo.Event.ReservationEventVO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class ReservationEventService {
    private final ReservationEventDao eventDao;
    private final ReservationBoothDao boothDao;
    private final ReservationEventValidator reservationEventValidator;

    public ReservationEventService(ReservationEventDao eventDao, ReservationBoothDao boothDao,
                                   ReservationEventValidator reservationEventValidator) {
        this.eventDao = eventDao;
        this.boothDao = boothDao;
        this.reservationEventValidator = reservationEventValidator;
    }

    @Transactional
    public Long createEvent(ReservationEventCreateVO requestParam){
        // 0. 행사 검증
        reservationEventValidator.validate(requestParam);

        // 1. 행사 등록
        ReservationEventVO event = new ReservationEventVO();
        event.setEventName(requestParam.getEventName());
        event.setLocation(requestParam.getLocation());

        eventDao.insertEvent(event);

        Long eventId = event.getEventId();

        // 2. 운영일 등록.
        for(ReservationEventDayVO day : requestParam.getDays()){
            day.setEventId(eventId);
            eventDao.insertEventDay(day);
        }

        // 3. 부스 주입.
        for(int row = 1; row <= requestParam.getBoothRows(); row++){
            for(int col = 1; col <= requestParam.getBoothCols(); col++){
                ReservationBoothVO booth = new ReservationBoothVO();
                booth.setEventId(eventId);
                booth.setPositionRow(row);
                booth.setPositionCol(col);
                booth.setBoothName(row + "-" + col);

                boothDao.insertBooth(booth);
            }
        }

        return eventId;
    }

    public List<ReservationEventVO> selectAllReservationEvent() {
        return eventDao.selectAllReservationEvent();
    }

    public ReservationEventDetailVO getEventDetail(Long eventId){
        ReservationEventVO event = eventDao.selectEventById(eventId);

        if(event == null){
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "행사를 찾을 수 없습니다."
            );
        }
        List<ReservationEventDayVO> days = eventDao.selectEventDays(eventId);

        ReservationEventDetailVO detail = new ReservationEventDetailVO();
        detail.setEventId(event.getEventId());
        detail.setEventName(event.getEventName());
        detail.setLocation(event.getLocation());
        detail.setDays(days);
        return detail;
    }

    public List<ReservationEventDayVO> getEventDays(Long eventId){
        return eventDao.selectEventDays(eventId);
    }
}
