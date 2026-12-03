package teamproject.common; // 이 파일이 속한 패키지

import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.DriverManager; // DriverManager: DB 연결을 만들어 주는 클래스
import java.sql.SQLException; // SQLException: DB 관련 오류

// JDBC(java.sql): 자바 프로그램이 DB와 대화하는 표준 방법.
//  - lib 폴더의 mysql-connector-j(MySQL 드라이버)가 실제 MySQL 서버와의 통신을 맡는다.
//  - Connection 객체 하나를 만들어 프로그램 전체 화면이 같이 쓴다.
public class DB_connection {//mySQL 연결 담당 클래스

    // MySQL 접속 정보
    private static final String URL = //URL
            "jdbc:mysql://mysql-3b00e226-minhyun030503-11b1.b.aivencloud.com:22196/team_project?sslMode=REQUIRED" // DB 주소: jdbc:mysql://서버:포트/DB이름, SSL 암호화 접속
            // [시간대] Aiven DB 서버는 UTC(한국보다 9시간 느림)로 동작한다.
            //  - connectionTimeZone=UTC : DB에 저장된 시각(NOW(), CURRENT_TIMESTAMP)을 UTC로 보고 읽는다.
            //  - forceConnectionTimeZoneToSession=true : 접속할 때 DB 세션 시간대도 UTC로 맞춰서 항상 같은 기준을 쓴다.
            //  → 읽어 온 시각은 Main에서 정한 한국시간(Asia/Seoul)으로 자동 변환되어 화면에 표시된다.
            //    (DATE 칸인 마감일 · 일정 날짜는 변환되지 않고 그대로 유지된다)
            + "&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true"; // DB 시각을 UTC로 읽는 설정

    private static final String USER = "avnadmin"; // DB 계정 이름 (비밀번호는 실행할 때 입력)

    // 데이터베이스 연결 메서드
    public static Connection getConnection(String password)//비밀번호를 매개변수로 전달받고, MySQL연결 객체 반환 메서드
            throws SQLException {//SQL관련 오류 발생 시 호출한 쪽(MAIN)으로 전달

        // 흐름 [시작 4] 드라이버가 MySQL에 접속해 Connection을 돌려줌 → 다시 Main으로
        return DriverManager.getConnection(URL, USER, password); //JDBC를 사용해 데이터베이스 연결 생성후 호출한 쪽(MAIN)으로 반환
    }
}
