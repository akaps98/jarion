import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { apiFetch, SessionExpiredError } from '../../common/api/apiFetch';
import './ReservationPage.css';

type Reservation = {
  reservationId: number;
  startTime: string;
  endTime: string;
  userName: string | null;
  status: string;
};

type Occupancy = {
  occupancyId: number;
  occupancyDate: string;
  eventName: string;
  boothName: string;
  reservations: Reservation[] | null;
};

const statusNames: Record<string, string> = { PENDING: '대기', ACCEPTED: '수락' };
const timeLabel = (value: string) => value.split('T')[1]?.slice(0, 5) ?? value;

export default function PhotographerReservationsPage() {
  const [occupancies, setOccupancies] = useState<Occupancy[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);
  const [processing, setProcessing] = useState<number | null>(null);
  const [feedback, setFeedback] = useState('');
  const processingLock = useRef(false);

  useEffect(() => {
    const controller = new AbortController();
    async function load() {
      try {
        const response = await apiFetch('/api/reservation/occupancies/me', { signal: controller.signal });
        if (response.status === 403) {
          setError('사진사 계정으로 이용할 수 있습니다.');
          return;
        }
        if (!response.ok) throw new Error('조회 실패');
        const data: Occupancy[] = await response.json();
        if (!controller.signal.aborted) {
          setOccupancies([...data].sort((a, b) => a.occupancyDate.localeCompare(b.occupancyDate) || a.occupancyId - b.occupancyId));
          setError('');
        }
      } catch (e) {
        if (!controller.signal.aborted && !(e instanceof SessionExpiredError)) setError('부스와 신청 내역을 불러오지 못했습니다.');
      } finally {
        if (!controller.signal.aborted) setLoading(false);
      }
    }
    void load();
    return () => controller.abort();
  }, [refresh]);

  function retry() { setLoading(true); setError(''); setRefresh(value => value + 1); }

  async function updateStatus(reservation: Reservation, status: 'ACCEPTED' | 'REJECTED') {
    if (processingLock.current) return;
    const action = status === 'ACCEPTED' ? '수락' : '거절';
    if (!window.confirm(`${reservation.userName ?? '예약자'}님의 ${timeLabel(reservation.startTime)} 촬영 신청을 ${action}할까요?`)) return;
    processingLock.current = true;
    setProcessing(reservation.reservationId);
    setFeedback('');
    try {
      const response = await apiFetch(`/api/reservation/reservations/${encodeURIComponent(reservation.reservationId)}/status`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status }),
      });
      if (response.ok) {
        setFeedback(`촬영 신청을 ${action}했습니다.`);
        retry();
      } else if (response.status === 409) {
        setFeedback('이미 처리되었거나 처리할 수 없는 신청입니다. 최신 내역을 확인해 주세요.');
        retry();
      } else if (response.status === 403) {
        setFeedback('신청을 처리할 권한이 없습니다.');
      } else {
        setFeedback('신청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.');
      }
    } catch (e) {
      if (!(e instanceof SessionExpiredError)) {
        setFeedback('처리 결과를 확인하지 못했습니다. 최신 내역을 확인해 주세요.');
        retry();
      }
    } finally {
      processingLock.current = false;
      setProcessing(null);
    }
  }

  return <main className="rv-page">
    <header className="rv-heading"><div><h1>내 부스와 촬영 신청</h1><p>오늘 이후 점유한 부스와 받은 촬영 신청을 확인하세요.</p></div></header>
    {feedback && <p className="rv-feedback" role="status">{feedback}</p>}
    {loading ? <p className="rv-help" role="status">부스와 신청 내역을 불러오는 중입니다.</p> : error ?
      <p className="rv-error" role="alert">{error} <button type="button" onClick={retry}>다시 시도</button></p> :
      occupancies.length === 0 ? <section className="rv-panel"><p className="rv-help">오늘 이후 점유한 부스가 없습니다.</p><Link to="/photographer/booths">부스 점유하기</Link></section> :
      <div className="rv-my-occupancies">{occupancies.map(occupancy => {
        const reservations = [...(occupancy.reservations ?? [])].sort((a, b) => a.startTime.localeCompare(b.startTime) || a.reservationId - b.reservationId);
        return <section className="rv-panel rv-my-occupancy" key={occupancy.occupancyId}>
          <div className="rv-panel-top"><h2>{occupancy.eventName}</h2><span className="rv-help">{occupancy.occupancyDate} · {occupancy.boothName} 부스</span></div>
          {reservations.length === 0 ? <p className="rv-help">아직 들어온 촬영 신청이 없습니다.</p> :
            <div className="rv-table-scroll"><table className="rv-reservation-table"><thead><tr><th scope="col">촬영 시간</th><th scope="col">예약자</th><th scope="col">상태</th><th scope="col">관리</th></tr></thead><tbody>
              {reservations.map(reservation => <tr key={reservation.reservationId}><td>{timeLabel(reservation.startTime)} ~ {timeLabel(reservation.endTime)}</td><td>{reservation.userName ?? '이름 없음'}</td><td><span className={`rv-reservation-state ${reservation.status === 'PENDING' ? 'pending' : reservation.status === 'ACCEPTED' ? 'accepted' : ''}`}>{statusNames[reservation.status] ?? reservation.status}</span></td><td>{reservation.status === 'PENDING' ? <div className="rv-actions"><button type="button" disabled={processing !== null} onClick={() => void updateStatus(reservation, 'ACCEPTED')}>{processing === reservation.reservationId ? '처리 중' : '수락'}</button><button type="button" disabled={processing !== null} onClick={() => void updateStatus(reservation, 'REJECTED')}>거절</button></div> : '—'}</td></tr>)}
            </tbody></table></div>}
        </section>;
      })}</div>}
  </main>;
}
