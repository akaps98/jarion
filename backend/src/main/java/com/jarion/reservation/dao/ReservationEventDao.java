package com.jarion.reservation.dao;

import com.jarion.reservation.vo.Event.ReservationEventVO;
import com.jarion.reservation.vo.Event.ReservationEventDayVO;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class ReservationEventDao {
    private final SqlSessionTemplate sqlSession;

    public ReservationEventDao(SqlSessionTemplate sqlSession) { this.sqlSession = sqlSession; }

    public int insertEvent(ReservationEventVO event){
        return sqlSession.insert("reservationEvent.insertEvent", event);
    }

    public int insertEventDay(ReservationEventDayVO day){
        return sqlSession.insert("reservationEvent.insertEventDay", day);
    }

    public List<ReservationEventVO> selectAllReservationEvent(){
        return sqlSession.selectList("reservationEvent.selectEvents");
    }

    public ReservationEventVO selectEventById(Long eventId){
        return sqlSession.selectOne("reservationEvent.selectEventById", eventId);
    }

    public List<ReservationEventDayVO> selectEventDays(Long eventId){
        return sqlSession.selectList("reservationEvent.selectEventDays", eventId);
    }
}
