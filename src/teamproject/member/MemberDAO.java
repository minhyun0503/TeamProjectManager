	package teamproject.member;

	import java.sql.Connection;
	import java.sql.PreparedStatement;
	import java.sql.ResultSet;
	import java.sql.SQLException;

	import javax.swing.table.DefaultTableModel;

	public class MemberDAO {

	    public static void loadMembers(
	            Connection conn,
	            DefaultTableModel tableModel,
	            int teamId) throws SQLException {

	        String sql = """
	                SELECT
	                    users.user_id,
	                    users.login_id,
	                    users.name,
	                    users.student_no,
	                    team_members.role,
	                    team_members.joined_at
	                FROM team_members
	                JOIN users
	                    ON team_members.user_id = users.user_id
	                WHERE team_members.team_id = ?
	                ORDER BY users.user_id
	                """;

	        tableModel.setRowCount(0);

	        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {

	            pstmt.setInt(1, teamId);

	            try (ResultSet rs = pstmt.executeQuery()) {

	                while (rs.next()) {

	                    Object[] row = {
	                        rs.getInt("user_id"),
	                        rs.getString("login_id"),
	                        rs.getString("name"),
	                        rs.getString("student_no"),
	                        rs.getString("role"),
	                        rs.getTimestamp("joined_at")
	                    };

	                    tableModel.addRow(row);
	                }
	            }
	        }
	    }

    public static void insertMember(
            Connection conn,
            int teamId,
            String loginId,
            String password,
            String name,
            String role) throws SQLException {

        String userSql = """
                INSERT INTO users (login_id, password, name, student_no)
                VALUES (?, ?, ?, ?)
                """;

        String memberSql = """
                INSERT INTO team_members (team_id, user_id, role)
                VALUES (?, ?, ?)
                """;

        boolean originalAutoCommit = conn.getAutoCommit();

        try {
            // 흐름 [팀원 4] 트랜잭션 시작: users INSERT → team_members INSERT → commit() → 다시 MemberFrame
            conn.setAutoCommit(false);

            int userId = 0;

            try (PreparedStatement pstmt =
                    conn.prepareStatement(userSql,
                            PreparedStatement.RETURN_GENERATED_KEYS)) {

                pstmt.setString(1, loginId);
                pstmt.setString(2, password);
                pstmt.setString(3, name);
                pstmt.setString(4, loginId);

                pstmt.executeUpdate();

                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        userId = rs.getInt(1);
                    } else {
                        throw new SQLException("회원 번호를 가져오지 못했습니다.");
                    }
                }
                
            }

            try (PreparedStatement pstmt = conn.prepareStatement(memberSql)) {

                pstmt.setInt(1, teamId);
                pstmt.setInt(2, userId);
                pstmt.setString(3, role);

                pstmt.executeUpdate();
            }

            conn.commit();

        } catch (SQLException e) {

            conn.rollback();

            throw e;

        } finally {

            conn.setAutoCommit(originalAutoCommit);
        }
    }

    public static void updateMember(
            Connection conn,
            int teamId,
            int userId,
            String name,
            String studentNo,
            String role) throws SQLException {

        String userSql = """
                UPDATE users
                SET name = ?, student_no = ?
                WHERE user_id = ?
                """;

        String memberSql = """
                UPDATE team_members
                SET role = ?
                WHERE team_id = ? AND user_id = ?
                """;

        boolean originalAutoCommit = conn.getAutoCommit();

        try {

            conn.setAutoCommit(false);

            try (PreparedStatement pstmt = conn.prepareStatement(userSql)) {

                pstmt.setString(1, name);
                pstmt.setString(2, studentNo);
                pstmt.setInt(3, userId);

                pstmt.executeUpdate();
            }

            try (PreparedStatement pstmt = conn.prepareStatement(memberSql)) {

                pstmt.setString(1, role);
                pstmt.setInt(2, teamId);
                pstmt.setInt(3, userId);

                pstmt.executeUpdate();
            }

            conn.commit();

        } catch (SQLException e) {

            conn.rollback();

            throw e;

        } finally {

            conn.setAutoCommit(originalAutoCommit);
        }
    }

 public static void deleteMember(Connection conn, int teamId, int userId) throws SQLException {

     String sql = """
         DELETE FROM team_members
         WHERE team_id = ? AND user_id = ?
         """;

     try (PreparedStatement pstmt = conn.prepareStatement(sql)) {

         pstmt.setInt(1, teamId);

         pstmt.setInt(2, userId);

         pstmt.executeUpdate();
     }
 }
	}
