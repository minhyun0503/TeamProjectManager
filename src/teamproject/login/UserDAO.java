package teamproject.login; // 이 파일이 속한 패키지

import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.PreparedStatement; // PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet; // ResultSet: SELECT 조회 결과
import java.sql.SQLException; // SQLException: DB 관련 오류

public class UserDAO { // users 표 관련 SQL을 담당하는 클래스

    // 로그인 확인 메서드: 성공하면 이름, 실패하면 null 반환
    public static String login(Connection conn, String loginId, String password) // 로그인 확인 메서드 (맞으면 이름 반환)
            throws SQLException { // DB 오류는 호출한 LoginFrame으로 넘김

        // ?는 나중에 값이 채워질 빈자리
        String sql = "SELECT name FROM users WHERE login_id = ? AND password = ?"; //SQL인젝션 방지

        // try (자원 선언) { } 은 try-with-resources 문법: 괄호 안에서 만든 객체를 블록이 끝나면 자동으로 close() 해 준다
        // (try { } finally { pstmt.close(); } 로 직접 닫는 것과 같은 뜻)
        // 흐름 [시작 9] SELECT를 실행해 맞으면 이름, 틀리면 null → 다시 LoginFrame.doLogin()
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (끝나면 자동으로 닫힘)

            // 첫 번째 ?에 아이디, 두 번째 ?에 비밀번호 채우기
            pstmt.setString(1, loginId); // 1번째 ?에 아이디 넣기
            pstmt.setString(2, password); // 2번째 ?에 비밀번호 넣기

            // SQL 실행 후 결과 받기
            try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (끝나면 자동으로 닫힘)

                // 일치하는 줄이 있으면 이름 반환
                if (rs.next()) { // 결과가 한 줄 있으면
                    return rs.getString("name"); // 맞으면 이름 반환
                }

                // 일치하는 줄이 없으면 로그인 실패
                return null; // 없으면 null 반환
            }
        }
    }

    // ===== DB·공통 담당 코드 시작 =====
    // 아이디(학번)로 사용자 번호(user_id)를 찾는 메서드. 없으면 0 반환
    // 로그인 성공 후 "누가 로그인했는지"를 LoginUser에 저장할 때 사용한다.
    public static int findUserId(Connection conn, String loginId) throws SQLException { // 아이디로 사용자 번호 찾기

        String sql = "SELECT user_id FROM users WHERE login_id = ?"; // 번호 찾는 SQL

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setString(1, loginId); // 1번째 ?에 아이디 넣기

            try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (자동으로 닫힘)
                if (rs.next()) { // 결과가 한 줄 있으면
                    return rs.getInt("user_id"); // 찾으면 번호 반환
                }
                return 0; // 없으면 0 반환
            }
        }
    }
    // ===== DB·공통 담당 코드 끝 =====
}