package teamproject.common;//이 파일이 속한 패키지

import java.sql.Connection;//Connection: DB 연결 객체
import java.sql.DriverManager;//DriverManager: DB 연결을 만들어 주는 클래스
import java.sql.SQLException;//SQLException: DB 관련 오류

public class DB_connection {//mySQL 연결 담당 클래스

    private static final String URL =//URL
            "jdbc:mysql://mysql-3b00e226-minhyun030503-11b1.b.aivencloud.com:22196/team_project?sslMode=REQUIRED"//DB 주소: jdbc:mysql://서버:포트/DB이름, SSL 암호화 접속
            + "&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true";//DB 시각을 UTC로 읽는 설정

    private static final String USER = "avnadmin";//DB 계정 이름 (비밀번호는 실행할 때 입력)

    public static Connection getConnection(String password)//비밀번호를 매개변수로 전달받고, MySQL연결 객체 반환 메서드
            throws SQLException {//SQL관련 오류 발생 시 호출한 쪽(MAIN)으로 전달

        // 흐름 [시작 4] 드라이버가 MySQL에 접속해 Connection을 돌려줌 → 다시 Main으로
        return DriverManager.getConnection(URL, USER, password);//JDBC를 사용해 데이터베이스 연결 생성후 호출한 쪽(MAIN)으로 반환
    }
}
