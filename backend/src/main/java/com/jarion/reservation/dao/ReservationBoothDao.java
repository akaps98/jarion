package com.jarion.reservation.dao;

import com.jarion.reservation.vo.Booth.ReservationBoothVO;
import com.jarion.reservation.vo.Booth.ReservationBoothSearchVO;
import java.time.LocalDate;

import com.jarion.reservation.vo.Occupancy.MyOccupancyVO;
import com.jarion.reservation.vo.Occupancy.ReservationOccupancyCreateVO;
import com.jarion.reservation.vo.Occupancy.ReservationOccupancyVO;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class ReservationBoothDao {
    private final SqlSessionTemplate sqlSession;

    public ReservationBoothDao(SqlSessionTemplate sqlSession) { this.sqlSession = sqlSession; }

    public List<ReservationBoothVO> selectAllReservationBooths() {
        return sqlSession.selectList("reservation.selectAllReservationBooths");
    }

    public int insertBooth(ReservationBoothVO booth){
        return sqlSession.insert("reservationBooth.insertBooth", booth);
    }

    public List<ReservationBoothVO> selectEventBoothsOfDays(Long eventId, LocalDate date){
        ReservationBoothSearchVO reservationBoothSearchVO = new ReservationBoothSearchVO(eventId, date);
        return sqlSession.selectList("reservationBooth.selectEventBoothsByDate", reservationBoothSearchVO);
    }

    public LocalDate selectOccupancyDate(ReservationOccupancyCreateVO request){
        return sqlSession.selectOne("reservationBooth.selectOccupancyDate", request);
    }

    public int insertOccupancy(ReservationOccupancyVO occupancyVO){
        return sqlSession.insert("reservationBooth.insertOccupancy", occupancyVO);
    }

    public List<MyOccupancyVO> selectMyOccupancies(Long userId){
        return sqlSession.selectList("reservationBooth.selectMyOccupancies", userId);
    }
}
