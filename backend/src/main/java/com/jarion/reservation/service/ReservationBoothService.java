package com.jarion.reservation.service;

import com.jarion.reservation.dao.ReservationBoothDao;
import com.jarion.reservation.dao.ReservationDao;
import com.jarion.reservation.vo.Booth.ReservationBoothVO;
import com.jarion.reservation.vo.Booth.ReservationTimeTableVO;
import com.jarion.reservation.vo.Occupancy.MyOccupancyVO;
import com.jarion.reservation.vo.ReservationReserveVO;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;

@Service
public class ReservationBoothService {
    private final ReservationBoothDao boothDao;
    private final ReservationDao reservationDao;

    public ReservationBoothService(ReservationBoothDao boothDao, ReservationDao reservationDao) {
        this.boothDao = boothDao;
        this.reservationDao = reservationDao;
    }

    public List<ReservationBoothVO> selectAllReservationBooths(){
        return boothDao.selectAllReservationBooths();
    }

    public List<ReservationBoothVO> getEventBooths(Long eventId, LocalDate date){
        List<ReservationBoothVO> eventBooths = boothDao.selectEventBoothsOfDays(eventId, date);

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

    public List<MyOccupancyVO> getMyOccupancies(Long eventId){
        List<MyOccupancyVO> occupancies = boothDao.selectMyOccupancies(eventId);

        for(MyOccupancyVO myOccupancy : occupancies){
            List<ReservationReserveVO> reservations = reservationDao.selectReservationOfOccupancy(myOccupancy.getOccupancyId());
            myOccupancy.setReservations(reservations);
        }

        return occupancies;
    }
}
