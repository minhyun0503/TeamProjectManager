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

    // ===== 내 정보 · 비밀번호 변경 (로그인·팀원 담당) 시작 =====

    // 사용자 번호로 내 정보(아이디, 이름, 학번)를 찾는 메서드
    // 결과는 글자 3개짜리 배열 {아이디, 이름, 학번}, 없으면 null 반환
    // 흐름 [내 정보 2] 내 정보 창을 열 때 MyInfoDialog에서 호출
    public static String[] findMyInfo(Connection conn, int userId) throws SQLException { // 내 정보 조회 메서드

        String sql = "SELECT login_id, name, student_no FROM users WHERE user_id = ?"; // 내 정보 조회 SQL

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, userId); // 1번째 ?에 사용자 번호 넣기

            try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (자동으로 닫힘)
                if (rs.next()) { // 결과가 한 줄 있으면
                    String studentNo = rs.getString("student_no"); // 학번 (비어 있을 수 있음)
                    if (studentNo == null) { // DB에 학번이 비어 있으면(NULL)
                        studentNo = ""; // 화면에 "null"이 보이지 않게 빈 글자로 바꿈
                    }
                    // new String[] { ... } : 값 3개를 담은 배열을 바로 만드는 문법
                    return new String[] { rs.getString("login_id"), rs.getString("name"), studentNo }; // 배열로 반환
                }
                return null; // 없으면 null 반환
            }
        }
    }

    // 내 정보(이름, 비밀번호)를 수정하는 메서드
    // - 현재 비밀번호가 맞을 때만 수정된다. (남이 내 자리에서 몰래 바꾸지 못하게)
    // - newPassword가 null이면 이름만 바꾸고 비밀번호는 그대로 둔다.
    // - 성공하면 true, 현재 비밀번호가 틀리면 false 반환
    // 흐름 [내 정보 4] 저장 버튼을 누르면 MyInfoDialog에서 호출
    public static boolean updateMyInfo(Connection conn, int userId, String currentPassword, // 내 정보 수정 메서드
            String newName, String newPassword) throws SQLException { // 새 이름, 새 비밀번호 (오류는 화면으로 넘김)

        String sql; // 실행할 SQL을 담을 변수
        if (newPassword == null) { // 비밀번호는 안 바꾸는 경우
            // WHERE에 password = ? 를 함께 걸어서 현재 비밀번호가 틀리면 바뀌는 줄이 0개가 된다
            sql = "UPDATE users SET name = ? WHERE user_id = ? AND password = ?"; // 이름만 바꾸는 SQL
        } else { // 비밀번호도 바꾸는 경우
            sql = "UPDATE users SET name = ?, password = ? WHERE user_id = ? AND password = ?"; // 이름과 비밀번호를 바꾸는 SQL
        }

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)
            if (newPassword == null) { // 이름만 바꾸는 SQL이면 ?가 3개
                pstmt.setString(1, newName); // 1번째 ?에 새 이름
                pstmt.setInt(2, userId); // 2번째 ?에 사용자 번호
                pstmt.setString(3, currentPassword); // 3번째 ?에 현재 비밀번호
            } else { // 비밀번호도 바꾸는 SQL이면 ?가 4개
                pstmt.setString(1, newName); // 1번째 ?에 새 이름
                pstmt.setString(2, newPassword); // 2번째 ?에 새 비밀번호
                pstmt.setInt(3, userId); // 3번째 ?에 사용자 번호
                pstmt.setString(4, currentPassword); // 4번째 ?에 현재 비밀번호
            }

            // executeUpdate(): INSERT·UPDATE·DELETE를 실행하고 "바뀐 줄 수"를 돌려준다
            int changedRows = pstmt.executeUpdate(); // UPDATE 실행
            return changedRows == 1; // 1줄 바뀌었으면 성공(true), 0줄이면 현재 비밀번호가 틀린 것(false)
        }
    }
    // ===== 내 정보 · 비밀번호 변경 (로그인·팀원 담당) 끝 =====
}