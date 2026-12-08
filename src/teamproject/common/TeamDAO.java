package teamproject.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TeamDAO {

    public static class TeamInfo {
        private final int teamId;
        private final String teamName;

        public TeamInfo(int teamId, String teamName) {
            this.teamId = teamId;
            this.teamName = teamName;
        }

        public int getTeamId() { return teamId; }
        public String getTeamName() { return teamName; }

        @Override
        public String toString() {
            return teamName + " (" + teamId + "번 팀)";
        }
    }

    public static List<TeamInfo> findMyTeams(Connection conn, int userId) throws SQLException {

        String sql = "SELECT t.team_id, t.team_name"
                + " FROM team_members m"
                + " JOIN teams t ON m.team_id = t.team_id"
                + " WHERE m.user_id = ?"
                + " ORDER BY t.team_id";

        List<TeamInfo> teams = new ArrayList<>();

        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, userId);

            rs = pstmt.executeQuery();
            while (rs.next()) {
                teams.add(new TeamInfo(rs.getInt("team_id"), rs.getString("team_name")));
            }
        } finally {
            if (rs != null) {
                rs.close();
            }
            if (pstmt != null) {
                pstmt.close();
            }
        }
        return teams;
    }

    public static boolean loginIdExists(Connection conn, String loginId) throws SQLException {

        String sql = "SELECT COUNT(*) FROM users WHERE login_id = ?";

        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, loginId);

            rs = pstmt.executeQuery();
            rs.next();
            return rs.getInt(1) > 0;
        } finally {
            if (rs != null) {
                rs.close();
            }
            if (pstmt != null) {
                pstmt.close();
            }
        }
    }

    public static int createTeamWithLeader(Connection conn,
            String teamName, String description,
            String loginId, String password, String name) throws SQLException {

        String memberSql = "INSERT INTO team_members (team_id, user_id, role) VALUES (?, ?, '팀장')";

        boolean originalAutoCommit = conn.getAutoCommit();
        try {
            // 흐름 [팀 만들기 4] 트랜잭션 시작: users → teams → team_members → commit()
            conn.setAutoCommit(false);

            int userId = insertUser(conn, loginId, password, name);
            int teamId = insertTeam(conn, teamName, description, userId);

            PreparedStatement pstmt = null;
            try {
                pstmt = conn.prepareStatement(memberSql);
                pstmt.setInt(1, teamId);
                pstmt.setInt(2, userId);
                pstmt.executeUpdate();
            } finally {
                if (pstmt != null) {
                    pstmt.close();
                }
            }

            conn.commit();
            return teamId;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }

    private static int insertUser(Connection conn, String loginId, String password, String name) throws SQLException {

        String sql = "INSERT INTO users (login_id, password, name, student_no) VALUES (?, ?, ?, ?)";

        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            pstmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS);
            pstmt.setString(1, loginId);
            pstmt.setString(2, password);
            pstmt.setString(3, name);
            pstmt.setString(4, loginId);
            pstmt.executeUpdate();

            rs = pstmt.getGeneratedKeys();
            rs.next();
            return rs.getInt(1);
        } finally {
            if (rs != null) {
                rs.close();
            }
            if (pstmt != null) {
                pstmt.close();
            }
        }
    }

    private static int insertTeam(Connection conn, String teamName, String description, int leaderId) throws SQLException {

        String sql = "INSERT INTO teams (team_name, description, leader_id) VALUES (?, ?, ?)";

        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            pstmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS);
            pstmt.setString(1, teamName);
            pstmt.setString(2, description);
            pstmt.setInt(3, leaderId);
            pstmt.executeUpdate();

            rs = pstmt.getGeneratedKeys();
            rs.next();
            return rs.getInt(1);
        } finally {
            if (rs != null) {
                rs.close();
            }
            if (pstmt != null) {
                pstmt.close();
            }
        }
    }
}
