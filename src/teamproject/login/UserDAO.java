package teamproject.login;//이 파일이 속한 패키지

import java.sql.Connection;//java.sql 모듈 - DB 연결
import java.sql.PreparedStatement;//java.sql 모듈 - ?를 채워 SQL을 실행 (SQL 인젝션 방지)
import java.sql.ResultSet;//java.sql 모듈 - SELECT 결과
import java.sql.SQLException;//java.sql 모듈 - DB 오류

public class UserDAO {//users 표 SQL만 담당하는 클래스 (DAO, 메서드는 전부 static이라 UserDAO.login()처럼 바로 부름)

    //로그인 확인: 아이디와 비밀번호가 둘 다 맞는 줄을 찾음 (LoginFrame.doLogin()에서 호출)
    public static String login(Connection conn, String loginId, String password)//맞으면 이름, 틀리면 null 반환
            throws SQLException {//DB 오류는 직접 처리하지 않고 부른 화면(LoginFrame)으로 넘김

        String sql = "SELECT name FROM users WHERE login_id = ? AND password = ?";//?는 나중에 값을 채울 빈자리 (값으로만 들어가서 SQL 인젝션 방지)

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (try-with-resources: 블록이 끝나면 자동으로 닫힘)

            pstmt.setString(1, loginId);//1번째 ?에 아이디 넣기
            pstmt.setString(2, password);//2번째 ?에 비밀번호 넣기

            try (ResultSet rs = pstmt.executeQuery()) {//SELECT 실행 → 결과 받기 (끝나면 자동으로 닫힘)

                if (rs.next()) {//결과가 한 줄 있으면 = 아이디·비밀번호가 맞음
                    return rs.getString("name");//이름 반환
                }

                return null;//없으면 null 반환 = 로그인 실패
            }
        }
    }

    //사용자 번호 찾기 (DB·공통 담당): 로그인 성공 후 LoginUser에 저장할 때 사용
    public static int findUserId(Connection conn, String loginId) throws SQLException {//아이디로 사용자 번호 찾기 (없으면 0)

        String sql = "SELECT user_id FROM users WHERE login_id = ?";//번호 찾는 SQL

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (자동으로 닫힘)
            pstmt.setString(1, loginId);//1번째 ?에 아이디 넣기

            try (ResultSet rs = pstmt.executeQuery()) {//SELECT 실행 (자동으로 닫힘)
                if (rs.next()) {//결과가 한 줄 있으면
                    return rs.getInt("user_id");//찾으면 번호 반환
                }
                return 0;//없으면 0 반환
            }
        }
    }

    //내 정보 조회: MyInfoDialog가 창을 열 때 사용
    public static String[] findMyInfo(Connection conn, int userId) throws SQLException {//내 정보 조회: {아이디, 이름, 학번} 배열 반환, 없으면 null

        String sql = "SELECT login_id, name, student_no FROM users WHERE user_id = ?";//내 정보 조회 SQL

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, userId);//1번째 ?에 사용자 번호 넣기

            try (ResultSet rs = pstmt.executeQuery()) {//SELECT 실행 (자동으로 닫힘)
                if (rs.next()) {//결과가 한 줄 있으면
                    String studentNo = rs.getString("student_no");//학번 (비어 있을 수 있음)
                    if (studentNo == null) {//DB에 학번이 비어 있으면(NULL)
                        studentNo = "";//화면에 "null"이 보이지 않게 빈 글자로 바꿈
                    }
                    return new String[] { rs.getString("login_id"), rs.getString("name"), studentNo };//값 3개를 배열로 만들어 반환
                }
                return null;//없으면 null 반환
            }
        }
    }

    //내 정보 수정: 현재 비밀번호를 WHERE 조건에 넣어서, 틀리면 바뀐 줄이 0개가 됨
    //newPassword가 null이면 이름만 바꾸고 비밀번호는 그대로 둠
    public static boolean updateMyInfo(Connection conn, int userId, String currentPassword,//내 정보 수정: 성공 true, 현재 비밀번호 틀림 false
            String newName, String newPassword) throws SQLException {//새 이름, 새 비밀번호 (오류는 화면으로 넘김)

        String sql;//실행할 SQL을 담을 변수
        if (newPassword == null) {//비밀번호는 안 바꾸는 경우
            sql = "UPDATE users SET name = ? WHERE user_id = ? AND password = ?";//이름만 바꾸는 SQL
        } else {//비밀번호도 바꾸는 경우
            sql = "UPDATE users SET name = ?, password = ? WHERE user_id = ? AND password = ?";//이름과 비밀번호를 바꾸는 SQL
        }

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (자동으로 닫힘)
            if (newPassword == null) {//이름만 바꾸는 SQL이면 ?가 3개
                pstmt.setString(1, newName);//1번째 ?에 새 이름
                pstmt.setInt(2, userId);//2번째 ?에 사용자 번호
                pstmt.setString(3, currentPassword);//3번째 ?에 현재 비밀번호
            } else {//비밀번호도 바꾸는 SQL이면 ?가 4개
                pstmt.setString(1, newName);//1번째 ?에 새 이름
                pstmt.setString(2, newPassword);//2번째 ?에 새 비밀번호
                pstmt.setInt(3, userId);//3번째 ?에 사용자 번호
                pstmt.setString(4, currentPassword);//4번째 ?에 현재 비밀번호
            }

            int changedRows = pstmt.executeUpdate();//UPDATE 실행 → 바뀐 줄 수를 돌려받음
            return changedRows == 1;//1줄 바뀌었으면 성공(true), 0줄이면 현재 비밀번호가 틀린 것(false)
        }
    }
}