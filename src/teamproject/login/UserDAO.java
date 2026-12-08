package teamproject.login;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserDAO {

    public static String login(Connection conn, String loginId, String password)
            throws SQLException {

        String sql = "SELECT name FROM users WHERE login_id = ? AND password = ?";

        // 흐름 [시작 9] SELECT를 실행해 맞으면 이름, 틀리면 null → 다시 LoginFrame.doLogin()
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, loginId);
            pstmt.setString(2, password);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (rs.next()) {
                    return rs.getString("name");
                }

                return null;
            }
        }
    }

    public static int findUserId(Connection conn, String loginId) throws SQLException {

        String sql = "SELECT user_id FROM users WHERE login_id = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, loginId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("user_id");
                }
                return 0;
            }
        }
    }

    // 흐름 [내 정보 2] 내 정보 창을 열 때 MyInfoDialog에서 호출
    public static String[] findMyInfo(Connection conn, int userId) throws SQLException {

        String sql = "SELECT login_id, name, student_no FROM users WHERE user_id = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String studentNo = rs.getString("student_no");
                    if (studentNo == null) {
                        studentNo = "";
                    }
                    return new String[] { rs.getString("login_id"), rs.getString("name"), studentNo };
                }
                return null;
            }
        }
    }

    // 흐름 [내 정보 4] 저장 버튼을 누르면 MyInfoDialog에서 호출
    public static boolean updateMyInfo(Connection conn, int userId, String currentPassword,
            String newName, String newPassword) throws SQLException {

        String sql;
        if (newPassword == null) {
            sql = "UPDATE users SET name = ? WHERE user_id = ? AND password = ?";
        } else {
            sql = "UPDATE users SET name = ?, password = ? WHERE user_id = ? AND password = ?";
        }

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            if (newPassword == null) {
                pstmt.setString(1, newName);
                pstmt.setInt(2, userId);
                pstmt.setString(3, currentPassword);
            } else {
                pstmt.setString(1, newName);
                pstmt.setString(2, newPassword);
                pstmt.setInt(3, userId);
                pstmt.setString(4, currentPassword);
            }

            int changedRows = pstmt.executeUpdate();
            return changedRows == 1;
        }
    }
}