# 자리온 예약 작업 인수인계

작성일: 2026-10-28. 대화에서 합의한 내용이며 실제 구현 완료를 뜻하지 않는다.

## 2026-11-12 Wiki 및 DB 확인
- Wiki master a1e75a7에 예약-DB-구조.md(실제 6개 예약 테이블 명세 및 Mermaid ERD), Home/사이드바 목차, 예약-개념.md 게시 완료.
- 기존 개념-설명-위키..md는 예약-개념.md로 이동. 마침표로 끝나는 기존 URL은 익명 HTTP 조회 시 Home으로 이동했고 Home도 기본 환영 문구여서 내용을 못 찾을 수 있었음. 새 주소 사용.
- JDBC 조회 결과 booth EVENT_ID/POSITION_ROW/POSITION_COL, FK/좌표 UNIQUE/CHECK 반영 완료 확인. 과거 미반영 기록 대체.
- 점유 STATUS/관리자 처리 정보와 승인 모드는 아직 DB에 없음. 점유의 관리자/자동 승인 지원은 새 요구이며 설정 단위/대기 선점 정책 미확정.
- 현재 예약 내역(최신 상태)은 기존 예약 테이블 조회로 가능. 전체 상태 변경 이력 보존은 별도 요구. 예약 CREATE_DT/UPDATE_DT는 아직 없음.

## 2026-11-05 실제 DB 재확인 (과거 기록보다 우선)
- 추가 재조회: occupancy.EVENT_DAY_ID NOT NULL 변경 및 reserve.CHK_RESERVE_DURATION/CHK_RESERVE_START 추가는 성공함. 아래의 해당 미적용 기록은 과거 상태임.
- booth의 EVENT_ID/POSITION_ROW/POSITION_COL 및 관련 FK/UNIQUE/CHECK는 여전히 없음. 사용자의 세 ALTER 중 첫 문장은 아직 반영 안 됨. 원인은 미확정.
- JDBC SHOW CREATE TABLE로 예약 관련 6개 테이블 확인: event, event_day, booth, booth_occupancy, reserve, slot. 모두 0행. 읽기 전용 조회만 수행.
- 행사/운영일/슬롯 신규 테이블의 PK/FK/UNIQUE/CHECK는 사용자 SQL대로 생성됨.
- booth에는 EVENT_ID/POSITION_ROW/POSITION_COL 아직 없음. 해당 ALTER 미적용.
- booth_occupancy.EVENT_DAY_ID 및 FK 존재하지만 NULL 허용. NOT NULL 변경 미적용.
- reserve에는 시간 순서 및 상태 CHECK만 있음. 30/60분 길이와 정시/30분 시작 CHECK 미적용.
- 촬영은 30분 또는 60분, 시작은 30분 단위 설계로 진행. 이전 1시간 고정/활성 생성 컬럼 제안은 현재 설계와 다름.
- slot의 UNIQUE(점유,슬롯시각), UNIQUE(사용자,슬롯시각)로 선점 충돌 방지. 대기/수락은 행 유지, 거절/취소 시 선점 행 삭제를 예약 상태 변경과 함께 트랜잭션 처리할 계획.
- 점유 논리 삭제 후 재점유 정책, 행사/날짜 일치, 예약-슬롯 값 일치와 슬롯 수 보장은 추가 설계/서버 검증 필요.

## 최신 DB 확인 (이 항목이 아래 과거 상태보다 우선)
- 사용자가 DBeaver에서 Alt+X로 기본 DDL 실행 후 JDBC SHOW CREATE TABLE로 확인함.
- reservation_booth, reservation_booth_occupancy, reservation_reserve 모두 생성됨. 확인 시 각 0행.
- 점유의 두 UNIQUE, 모든 PK/FK, 예약의 시간 순서 CHECK 및 상태 CHECK 존재.
- 활성 예약 중복 방지 생성 컬럼/UNIQUE, 정확히 1시간 CHECK, 논리 삭제 후 재점유 개선은 아직 미적용.
- 실제 연결 서버는 SELECT VERSION() 결과 13.1.1-MariaDB였음. 제공 덤프 버전과 다름.
- DBeaver에서는 Ctrl+Enter 실행 당시 CONSTRAINT 단독 실행처럼 보이는 구문 오류가 났고 Alt+X 스크립트 실행으로 생성 성공. 정확한 편집기 구분자 설정 원인은 확정하지 않음.

## 2026-11-01 로컬 코드 재확인 및 UI 방향
- 이후 사용자 승인으로 React 예약 데모 구현: frontend/src/reservation/demoData.ts, pages/ReservationPage.tsx 및 CSS. 공통 Header 모바일 줄바꿈 보완.
- 4x4 예시 부스, 날짜, 10~18시 시작 정시 1시간, 코스어 신청/사진사 점유 및 수락·거절 체험. 역할 전환은 명시적인 데모이며 실제 권한 부여 아님.
- 데모 데이터는 메모리에만 저장하고 새로고침 시 초기화. 실제 API/DB 쓰기 연결 없음. UI에 데모 명시.
- 현재 로컬 HEAD d624fc2. 원격 fetch/pull 없이 로컬 기준 확인.
- 커뮤니티 글/댓글 작성 API 및 프론트 호출, /mypage 경로, 공통 apiFetch의 401 로그인 이동 처리가 추가되어 있음.
- ReservationPage는 여전히 제목만 표시. reservationQuery.xml은 비어 있음. 예약 등록/점유/수락/거절 API 미구현.
- 조회 API: /api/reservation/allBooths, /allReservations, /booths/{boothId}/reservations?date=YYYY-MM-DD.
- 예약 VO userId는 여전히 String. 예약 VO에 occupancyId 없음. DAO SQL 이름에는 날짜 전환 전 DayOfWeek 이름이 남음.
- 사용자는 N*N 부스 배치를 영화 좌석 예매 같은 UI/UX로 구현하려 함. 사진사=날짜별 부스 선점, 코스어=점유된 부스의 시간 예약이라는 차이를 반영해야 함.
- DB의 기본 부스 구조에는 행/열 좌표 없음. 실제 공간 배치면 좌표/통로 등 설계 검토, 단순 목록 격자면 프론트 배치로 가능.
- React Native 앱 확장 가능 여부 질문. 현재 Vite 웹을 자동 변환하는 것은 아니며 UI/라우팅/브라우저 API는 별도 대응 필요.

## 사용자와 프로젝트
- 저장소: https://github.com/akaps98/jarion (로컬 F:/Spring).
- 사용자는 Reservation 담당이며 Spring을 학습 중이다. 한국어로 단계적으로 설명한다.
- React/TypeScript/Vite, Java 21/Spring Boot, MyBatis SqlSessionTemplate, MariaDB/InnoDB.
- 서버 세션 loginUser로 인증. 역할 USER=코스어, PHOTO=사진사, ADMIN=관리자.
- 연결 설정은 backend/src/main/resources/config.properties. JDBC SELECT 1 접속 성공 이력 있음. 비밀정보 출력 금지.
- 제공된 덤프: 서버 MariaDB 10.6.18, utf8mb4_general_ci. users.USER_ID는 signed BIGINT, Java는 Long 권장.
- users.STATUS 기본값 ACTIVE, 덤프 데이터와 기존 로그인 SQL은 Y 사용: 불일치 주의.
- 기존 수정 및 스테이징된 사용자 작업을 보존한다. gradlew 앞 빈 줄, package-lock v3→v1 변경 이력은 재확인 필요.

## 확정한 업무 규칙
- 부스는 독립적이다. 사진사는 하루 단위로 부스를 점유한다.
- 부스 하나는 같은 날짜에 사진사 한 명만 점유한다.
- 사진사 한 명은 같은 날짜에 부스 한 개만 점유한다.
- 코스어는 해당 점유에 촬영 예약을 신청하며 사진사는 자신의 점유에 속한 신청만 수락/거절한다.
- 신청 시점부터 시간을 선점한다. PENDING과 ACCEPTED는 시간을 차지하고 REJECTED는 반환한다.
- 코스어는 같은 시간대에 부스 한 개만 예약할 수 있다. 촬영은 1시간 단위.
- 정시 슬롯(10:00~11:00 등)인지는 아직 명시적인 답변 없음. 정시 제약은 가정으로 제안할 것.
- isUsing/isActivating 이름은 사용자 의사로 유지. 정확한 업무 의미를 임의로 변경하지 않는다. 상태별 선점은 STATUS로 판단한다.

## 제안한 테이블 구조 (실제 생성 여부 확인 필요)
- reservation_booth: BOOTH_ID PK, BOOTH_NAME, DELETE_YN, IS_USING. 고정 사진사는 없음.
- reservation_booth_occupancy: OCCUPANCY_ID PK, BOOTH_ID FK, USER_ID(사진사) FK, OCCUPANCY_DATE DATE, DELETE_YN.
- reservation_reserve: RESERVATION_ID PK, OCCUPANCY_ID FK, USER_ID(코스어) FK, START_TIME/END_TIME DATETIME, STATUS, IS_ACTIVATING, DELETE_YN.
- 예약의 BOOTH_ID 및 USER_NAME은 JOIN으로 VO에 채울 수 있다. VO와 테이블은 일대일일 필요 없음.
- 점유의 기존 제안 UNIQUE(BOOTH_ID,OCCUPANCY_DATE), UNIQUE(USER_ID,OCCUPANCY_DATE)는 논리 삭제 후 재점유를 막음. 활성 행에만 적용하는 설계로 개선 필요.
- 단순 UNIQUE(USER_ID,START_TIME)는 거절 이력도 재신청을 막음. 활성 예약만 유일하도록 설계 필요.

## 코드 현황/주의
- ReservationSearchVO와 ReservationTimeTableVO는 LocalDate date, 예약 시간은 LocalDateTime으로 전환.
- Controller는 PathVariable boothId + 선택적 RequestParam date로 합침. 중복 reservation 경로 정리 권장.
- DAO SQL 이름에 reservation namespace 붙이고 DayOfWeek 이름을 Date로 정리 제안.
- XML 쿼리, 테이블 DDL, React 순으로 학습/구현 중. 현재 파일을 다시 확인할 것.
- boolean VO에 CHAR Y/N을 쓸 경우 명시적 변환 필요.

## 다음 작업
- 활성 상태에만 적용하는 UNIQUE/생성 컬럼으로 중복 예약과 논리 삭제 후 재점유 설계.
- 1시간 및 정시 여부 CHECK, 점유 날짜와 일치하는지 검증.
- PHOTO 역할 확인과 소유자 권한 확인은 Service에서 처리; SQL만 강제하려면 트리거/프로시저 및 변경 경로까지 설계 필요.
- @Transactional만으로 중복 방지 불가. 점유 잠금만으로 다른 부스에 대한 동일 코스어 중복도 막지 못함. DB UNIQUE로 보장할 수 있는 부분 우선 적용.
- 점유 취소/재점유 전 대기·수락 예약을 함께 정리하고 날짜/점유자 변경을 막는 정책 필요.
- 메모 작성 당시 실제 DB에 예약 DDL을 실행하지 않음.

## 2026-11-12 작업 마무리 — 현재 코드 기준
- DAO insertEvent/insertEventDay/insertBooth 및 selectAllReservationEvent가 XML과 연결됨.
- Service.createEvent @Transactional: 행사 INSERT → 생성 ID 회수 → 운영일 등록 → 행×열 부스 등록. day.setEventId(eventId) 수정 확인.
- 기존 Service 개별 INSERT 전달 메서드는 제거됐고 DAO 메서드는 유지됨.
- AdminEventController(com.jarion.Admin.Controller) 추가: 로그인/ADMIN 확인, 201 + eventId 반환. 현재 경로 /api/acmin/events 오타 있음. 다음 작업에서 /api/admin/events로 수정 필요.
- EventController GET /api/events에서 ResponseEntity.ok(EventLists)로 목록 반환. Service/DAO/selectEvents 연결됨. 목록 쿼리는 생성/수정 시각 조회, ORDER BY 없음.
- /api/events는 현재 공통 인터셉터로 로그인 필요. 비로그인 공개 정책 미확정.
- 입력 검증, 실제 HTTP/등록/롤백 테스트 및 빌드 검증은 아직 수행하지 않음. 다음 우선 작업은 관리자 경로 오타, 입력 검증, 등록/롤백 검증, 행사 상세 연결.
- 미사용 Date import, 대문자 패키지/지역 변수 이름 정리 권장. 기존 부스/예약 조회 네 개 SQL은 미작성.
- Wiki에 예약-개발-진행 페이지와 목차 링크 추가. 이번 정리는 문서만 변경하며 애플리케이션 코드와 DB는 변경하지 않음.
- Git 상태상 frontend/src/reservation/demoData.ts와 pages/ReservationPage.css가 여전히 untracked. 예약 화면 import 대상이라 공유 전에 누락 없이 커밋 필요.

## 2026-11-16 관리자 행사 등록 프론트 구현
- frontend/src/admin/pages/AdminEventPage.tsx 및 CSS 추가, /admin 경로 연결.
- Header 세션에서 ADMIN인 경우 행사 관리 메뉴 표시. 페이지도 별도 세션/역할 검사하며 실제 서버 권한 검사는 유지.
- POST /api/admin/events에 행사 이름/장소/행열/날짜별 운영시간 전달. 기존 브라우저 쿠키와 Vite /api 프록시 사용. 세션값 수동 복사 불필요.
- 날짜 추가/삭제, 미리보기, 총 400개 및 개별 1~60 범위 검사, 입력 필수/날짜 중복/시간 순서 검사, 중복 클릭 차단.
- 성공 시 eventId 표시 및 GET /api/events 목록 재조회. 401 로그인 이동, 403 접근 차단, 입력 및 서버 오류 표시.
- 실제 DB 저장을 수행하는 화면으로 데모와 구분. 자동으로 등록 API를 호출해 데이터를 만들지는 않음.
- npm run build 및 수정 프론트 파일 ESLint 통과. 브라우저 UI/실제 관리자 등록은 미검증, 로컬 Playwright 없음.

## 2026-11-16 UI 선호 및 레이아웃 변경
- 사용자 요청: AI 특유의 카드/히어로/대시보드 레이아웃을 피하고 아카라이브 같은 밀도 있는 게시판형 구성 선호. 기존 색상은 허용.
- arca.live 직접 열기는 도구에서 실패하여 실물 화면 확인은 못 함. 게시판형 원칙에 따라 변경.
- 관리자: 단일 열 입력 폼, 구분선/작은 제목, 하단 요약과 등록 버튼, 행사 목록을 표로 변경. 장식적 소개 문구와 사이드 미리보기 제거.
- 예약 데모: 큰 소개 문구 축소, 둥근 카드/그림자/이동 효과 제거, 간격과 패널 밀도 조정. 부스 격자 기능 유지.
- npm run build 및 src/admin, src/reservation ESLint 통과. 브라우저 시각 검증 및 DB 쓰기 미실행.

## 2026-11-16 행사 등록 자동 테스트
- 사용자가 Postman POST 행사 등록 eventId=1 및 GET /api/events에서 등록 내역 반환 확인.
- H2 테스트 의존성 및 EventTestConfiguration/행사 3개 테이블 테스트 스키마 추가. 실제 개발 설정/DB를 읽지 않는 별도 Spring 구성.
- Validator 경계값, Bean Validation 필수값/중첩 검증, 실제 MyBatis 저장/생성 ID/조회, 운영일 실패/부스 중간 실패 롤백, 기존 행사 보존, 논리 삭제 조회 테스트 추가.
- gradlew test --tests "com.jarion.reservation.*" 실행 통과. 테스트 자체에 @Transactional 없음.
- H2 검증이므로 실제 MariaDB SQL/동시성 및 HTTP/세션/권한 자동 검증은 미포함. 기존 BackendApplicationTests는 개발 설정 의존 가능해 실행 대상에서 제외.
- 실행 방법/한계: backend/src/test/README.md.

## 2026-11-16 테스트 구성 단순화 (최신)
- 사용자 요청으로 EventTestConfiguration, H2 DB 통합 테스트, event-test-schema.sql 및 H2 의존성 삭제.
- Validator 및 Bean Validation 테스트는 유지하고 DB 통합 테스트의 fixture 의존성 제거.
- 실제 DB는 현재 MariaDB를 Postman/DBeaver로 확인하는 방향. DB 관련 자동 테스트로 대체했다고 주장하지 않음.
- src/test/README.md도 최신 테스트 범위로 수정. 기존 H2 10개 통과 기록은 제거 전 상태.

## 2026-11-16 관리자 일정 입력 단순화
- 사용자 요청: 운영일별 추가/삭제 대신 시작일·종료일, 모든 날 공통 운영 시작/종료 시각 사용.
- AdminEventPage 수정 완료. 양 끝 날짜 포함한 모든 날짜를 UTC 날짜 계산으로 days 배열로 확장해 기존 API 전달. 같은 날짜는 하루 행사, 종료일 역전 차단.
- 기존 DB/API 형식 유지. npm run build 및 src/admin ESLint 통과. 실제 DB 저장 미실행.

## 2026-11-16 작업 마무리 (이전 진행 기록보다 우선)
- getEventDetail 연결 완료 코드 확인: EventController GET /api/events/{eventId} → Service.getEventDetail → DAO selectEventById/selectEventDays → 기존 XML. 행사 미존재 시 404, 상세 VO에 기본정보+days 조합.
- 관리자 경로 /api/admin 수정, @Valid 및 VO 필수/범위 검증, Validator 총 400개 제한 연결 완료.
- 사용자가 Postman 등록/목록 및 초과/중복 롤백 수동 테스트 성공 보고. 상세 HTTP/404 테스트는 미실행.
- H2 구성은 삭제된 상태가 최종. DB 없는 검증 테스트 6개 통과; 실제 MariaDB 테스트 자동화 미구현.
- 프론트: 관리자 실제 등록 폼과 목록, 시작일/종료일+공통 시간, 로그인 보호 라우터, 게시판형 레이아웃, 로고 범위 수정 완료. 예약 화면은 여전히 데모.
- 다음 작업: 상세 API 수동 확인 → 날짜별 부스·점유 조회 → 예약 프론트 실제 조회 연동.
- 오늘 정리한 내용은 Wiki 예약-개발-진행 페이지에도 반영. 소스 커밋/푸시는 사용자가 수행.
