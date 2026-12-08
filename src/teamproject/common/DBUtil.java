package teamproject.common;//이 파일이 속한 패키지

import java.sql.PreparedStatement;//PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet;//ResultSet: SELECT 조회 결과
import java.sql.SQLException;//SQLException: DB 관련 오류
import java.sql.Statement;//Statement: SQL 실행 객체 (PreparedStatement의 부모)
import java.sql.Types;//Types: SQL 자료형 상수(setNull에 사용)

public class DBUtil {//여러 DAO가 같이 쓰는 DB 도우미 static 메서드 모음

    public static void close(ResultSet rs, Statement stmt) throws SQLException {//다 쓴 rs·stmt를 닫는 메서드 (null이면 건너뜀)
        if (rs != null) {//rs를 만들었을 때만
            rs.close();//rs 닫기
        }
        if (stmt != null) {//stmt를 만들었을 때만 (PreparedStatement도 Statement라서 받을 수 있음 = 업캐스팅)
            stmt.close();//stmt 닫기
        }
    }

    public static void setUserOrNull(PreparedStatement pstmt, int index, int userId) throws SQLException {//사용자 번호를 ?에 넣는 메서드
        if (userId > 0) {//로그인 정보가 있으면
            pstmt.setInt(index, userId);//번호 넣기
        } else {//로그인 정보가 없으면
            pstmt.setNull(index, Types.INTEGER);//NULL 넣기
        }
    }
}
