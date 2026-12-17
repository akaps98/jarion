import { useEffect, useRef, useState } from 'react';
import { apiFetch, SessionExpiredError } from '../../common/api/apiFetch';
import './ReservationPage.css';

type Event = { eventId: number; eventName: string; location: string };
type Day = { eventDayId: number; eventDate: string; openTime: string; closeTime: string };
type Detail = Event & { days: Day[] };
type Booth = { boothId: number; boothName: string; positionRow: number; positionCol: number; occupancyId: number | null; userName: string | null };

async function getJson<T>(url: string, signal: AbortSignal): Promise<T> {
  const response = await apiFetch(url, { signal });
  if (!response.ok) throw new Error(`조회 실패 (${response.status})`);
  return response.json();
}

export default function PhotographerBoothPage() {
  const [access, setAccess] = useState<'loading' | 'allowed' | 'denied'>('loading');
  const [events, setEvents] = useState<Event[]>([]);
  const [eventId, setEventId] = useState('');
  const [detail, setDetail] = useState<Detail | null>(null);
  const [date, setDate] = useState('');
  const [booths, setBooths] = useState<Booth[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [loading, setLoading] = useState('');
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [refresh, setRefresh] = useState(0);
  const lock = useRef(false);

  useEffect(() => {
    const controller = new AbortController();
    async function load() {
      try {
        const user = await getJson<{ userRole: string }>('/api/auth/session', controller.signal);
        if (user.userRole !== 'PHOTO') { setAccess('denied'); return; }
        setAccess('allowed');
        setLoading('행사 목록을 불러오는 중입니다.');
        const list = await getJson<Event[]>('/api/events', controller.signal);
        setEvents(list);
        setEventId(list.length ? String(list[0].eventId) : '');
        setLoading('');
      } catch (e) {
        if (!controller.signal.aborted && !(e instanceof SessionExpiredError)) { setError('행사 목록 또는 사용자 정보를 불러오지 못했습니다.'); setLoading(''); }
      }
    }
    void load();
    return () => controller.abort();
  }, []);

  useEffect(() => {
    if (!eventId) return;
    const controller = new AbortController();
    getJson<Detail>(`/api/events/${encodeURIComponent(eventId)}`, controller.signal)
      .then(data => { setDetail(data); setDate(data.days[0]?.eventDate ?? ''); setLoading(''); })
      .catch(e => { if (!controller.signal.aborted && !(e instanceof SessionExpiredError)) { setError('행사 정보를 불러오지 못했습니다.'); setLoading(''); } });
    return () => controller.abort();
  }, [eventId]);

  useEffect(() => {
    if (!eventId || !date) return;
    const controller = new AbortController();
    getJson<Booth[]>(`/api/events/${encodeURIComponent(eventId)}/booths?date=${encodeURIComponent(date)}`, controller.signal)
      .then(data => { setBooths(data); setLoading(''); })
      .catch(e => { if (!controller.signal.aborted && !(e instanceof SessionExpiredError)) { setError('부스 정보를 불러오지 못했습니다.'); setLoading(''); } });
    return () => controller.abort();
  }, [eventId, date, refresh]);

  const day = detail?.days.find(item => item.eventDate === date);
  const selected = booths.find(item => item.boothId === selectedId);
  const columns = Math.max(1, ...booths.map(item => item.positionCol));
  const rows = Math.max(1, ...booths.map(item => item.positionRow));
  function changeEvent(value: string) { setEventId(value); setDetail(null); setDate(''); setBooths([]); setSelectedId(null); setFeedback(''); setError(''); setLoading(value ? '행사 정보를 불러오는 중입니다.' : ''); }
  function changeDate(value: string) { setDate(value); setBooths([]); setSelectedId(null); setFeedback(''); setError(''); setLoading(value ? '부스 정보를 불러오는 중입니다.' : ''); }

  async function submitOccupancy() {
    if (lock.current || !selected || selected.occupancyId != null || !day?.eventDayId) return;
    lock.current = true;
    setSubmitting(true);
    setFeedback('');
    try {
      const response = await apiFetch('/api/reservation/occupancies', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ boothId: selected.boothId, eventDayId: day.eventDayId }),
      });
      if (response.ok) {
        setFeedback('부스 점유가 완료되었습니다.');
        setLoading('최신 부스 정보를 불러오는 중입니다.');
        setRefresh(value => value + 1);
      } else if (response.status === 409) {
        setFeedback('이미 점유된 부스이거나 해당 날짜에 점유한 부스가 있습니다.');
        setLoading('최신 부스 정보를 불러오는 중입니다.');
        setRefresh(value => value + 1);
      } else if (response.status === 403) {
        setFeedback('사진사 계정으로만 부스를 점유할 수 있습니다.');
      } else if (response.status === 400 || response.status === 404 || response.status === 425) {
        setFeedback('부스 또는 운영일을 확인해 주세요. 지난 운영일은 점유할 수 없습니다.');
      } else {
        setFeedback('점유 요청을 처리하지 못했습니다. 잠시 후 다시 확인해 주세요.');
      }
    } catch (e) {
      if (!(e instanceof SessionExpiredError)) setFeedback('신청 결과를 확인하지 못했습니다. 다시 신청하기 전에 부스 상태를 확인해 주세요.');
    } finally {
      lock.current = false;
      setSubmitting(false);
    }
  }

  return <main className="rv-page">
    <header className="rv-heading"><div><h1>사진사 부스 점유</h1><p>행사와 운영일을 선택한 후 비어 있는 부스를 하루 단위로 점유합니다.</p></div></header>
    {access === 'denied' ? <p role="alert" className="rv-error">사진사 계정으로 이용할 수 있습니다.</p> : <>
      <section className="rv-panel rv-filters" aria-label="행사 선택">
        <label>행사 <select value={eventId} onChange={e => changeEvent(e.target.value)} disabled={submitting || access !== 'allowed'}>{events.length === 0 && <option value="">등록된 행사가 없습니다</option>}{events.map(event => <option key={event.eventId} value={event.eventId}>{event.eventName} · {event.location}</option>)}</select></label>
        <label>날짜 <select value={date} onChange={e => changeDate(e.target.value)} disabled={submitting || !detail?.days.length}>{!detail?.days.length && <option value="">운영일 없음</option>}{detail?.days.map(item => <option key={item.eventDayId} value={item.eventDate}>{item.eventDate}</option>)}</select></label>
      </section>
      {error && <p className="rv-error" role="alert">{error} <button type="button" onClick={() => window.location.reload()}>다시 시도</button></p>}
      {loading && <p role="status" className="rv-help">{loading}</p>}
      {!loading && !error && detail && !detail.days.length && <p className="rv-help">등록된 운영일이 없습니다.</p>}
      {!loading && !error && date && <div className="rv-workspace">
        <section className="rv-panel" aria-labelledby="photo-booth-title"><div className="rv-panel-top"><h2 id="photo-booth-title">부스 선택</h2><span className="rv-help">{date} · {day?.openTime.slice(0, 5)}~{day?.closeTime.slice(0, 5)}</span></div>
          {booths.length === 0 ? <p className="rv-help">등록된 부스가 없습니다.</p> : <div className="rv-grid-scroll"><div className="rv-grid" style={{ gridTemplateColumns: `repeat(${columns}, minmax(80px, 1fr))`, gridTemplateRows: `repeat(${rows}, auto)` }} aria-label="부스 배치">{booths.map(booth => <button key={booth.boothId} type="button" disabled={submitting} style={{ gridRow: booth.positionRow, gridColumn: booth.positionCol }} className={`rv-booth ${booth.occupancyId != null ? 'occupied' : 'empty'} ${selectedId === booth.boothId ? 'selected' : ''}`} aria-pressed={selectedId === booth.boothId} onClick={() => { setSelectedId(booth.boothId); setFeedback(''); }}><strong>{booth.boothName}</strong><small>{booth.occupancyId != null ? `${booth.userName ?? '사진사'} 점유` : '미점유'}</small></button>)}</div></div>}
          <div className="rv-legend"><span><i className="occupied" />점유됨</span><span><i className="empty" />미점유</span><span><i className="selected" />선택</span></div>
        </section>
        <section className="rv-panel rv-summary"><h2>점유 신청</h2>{selected ? <><div className="rv-info"><span>{selected.boothName}</span><div><strong>{selected.occupancyId == null ? '미점유 부스' : '이미 점유된 부스'}</strong><p>{date} · 하루 점유</p></div></div><p className="rv-help">한 날짜에 한 부스만 점유할 수 있습니다. 신청이 완료되면 즉시 점유됩니다.</p><button type="button" className="rv-submit" disabled={submitting || selected.occupancyId != null || !day?.eventDayId} onClick={submitOccupancy}>{submitting ? '신청 중...' : '부스 점유하기'}</button></> : <p className="rv-help">부스를 선택해 주세요.</p>}{feedback && <p className="rv-feedback" role="status">{feedback}</p>}</section>
      </div>}
    </>}
  </main>;
}
