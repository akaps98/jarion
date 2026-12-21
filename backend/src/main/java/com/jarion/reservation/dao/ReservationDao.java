package com.jarion.reservation.dao;

import com.jarion.reservation.enums.ReservationStatus;
import com.jarion.reservation.vo.ReservationReserveVO;
import com.jarion.reservation.vo.ReservationSearchVO;
import com.jarion.reservation.vo.Validate.ReservationValidateVO;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class ReservationDao {
    private final SqlSessionTemplate sqlSession;

    public ReservationDao(SqlSessionTemplate sqlSession) {this.sqlSession = sqlSession;}

    //전체 예약 조회
    public List<ReservationReserveVO> selectAllReservationReserves(){
        return sqlSession.selectList("reservation.selectAllReservationReserves");
    }

    // 특정 부스의 전체 예약 조회
    public List<ReservationReserveVO> selectAllReservationOfBooths(Long boothId){
        return sqlSession.selectList("reservation.selectAllReservationOfBooths", boothId);
    }

    //해당 '부스'의 특정 날짜 모든 예약 조회.
    public List<ReservationReserveVO> selectAllReservationOfBooths(ReservationSearchVO reservationSearchVO){
        return sqlSession.selectList("reservation.selectAllReservationOfDayOfWeekOfBooths", reservationSearchVO);
    }

    public List<ReservationReserveVO> selectReservationOfOccupancy(Long occupancyId){
        return sqlSession.selectList("reservation.selectReservationOfOccupancy", occupancyId);
    }

    public ReservationValidateVO selectReservationTarget(Long occupancyId){
        return sqlSession.selectOne("reservation.selectReservationTarget", occupancyId);
    }

    public int countConflictingSlots(
            Long occupancyId,
            Long userId,
            LocalDateTime slotStart
    ){
        Map<String, Object> params = new HashMap<>();
        params.put("occupancyId", occupancyId);
        params.put("userId", userId);
        params.put("slotStart", slotStart);

        return sqlSession.selectOne("reservation.countConflictingSlots", params);
    }

    public int insertReservation(ReservationReserveVO reservation){
        return sqlSession.insert("reservation.insertReservation", reservation);
    }

    public int insertReservationSlot(
            Long reservationId,
            Long occupancyId,
            Long userId,
            LocalDateTime slotStart
    ){
        Map<String, Object> params = new HashMap<>();
        params.put("reservationId", reservationId);
        params.put("occupancyId", occupancyId);
        params.put("userId", userId);
        params.put("slotStart", slotStart);

        return sqlSession.insert("reservation.insertReservationSlot", params);
    }


    public int updateReservationStatus(
            Long reservationId,
            Long photographerId,
            ReservationStatus status
    )
    {
        Map<String, Object> params = new HashMap<>();
        params.put("reservationId", reservationId);
        params.put("photographerId", photographerId);
        params.put("status", status);

        return sqlSession.update("reservation.updateReservationStatus", params);
    }


    public int deleteReservationSlots(Long reservationId){
        return sqlSession.delete("reservation.deleteReservationSlots", reservationId);
    }
}
