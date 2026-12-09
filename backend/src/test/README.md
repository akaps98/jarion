# 행사 등록 테스트

```powershell
cd F:\Spring\backend
.\gradlew.bat test --tests "com.jarion.reservation.*"
```

- ReservationEventValidatorTest: 부스 총개수 상한과 경계값 검사.
- ReservationEventRequestValidationTest: 필수값, 행·열 범위, 빈 운영일 목록, 운영일 내부 필수값 검사.

두 테스트 모두 DB 접속 없이 실행합니다. 사용자 요청으로 H2 DB와 테스트 전용 Spring 구성 및 DB 통합 테스트는 제거했습니다.

실제 MariaDB 등록/조회/롤백은 현재 Postman과 DBeaver로 확인합니다. 위 단위 테스트가 DB 동작이나 트랜잭션까지 검증하는 것은 아닙니다.

기존 BackendApplicationTests는 전체 애플리케이션을 로딩하므로 개발 DB 설정에 의존할 수 있습니다. 위 명령은 해당 테스트를 제외합니다.
