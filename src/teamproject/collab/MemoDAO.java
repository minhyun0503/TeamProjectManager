package teamproject.collab;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;

public class MemoDAO {

    public static class MemoInfo {
        private final String content;
        private final int version;
        private final String updatedByName;
        private final Timestamp updatedAt;

        public MemoInfo(String content, int version, String updatedByName, Timestamp updatedAt) {
            this.content = content;
            this.version = version;
            this.updatedByName = updatedByName;
            this.updatedAt = updatedAt;
        }

        public String getContent() { return content; }
        public int getVersion() { return version; }
        public String getUpdatedByName() { return updatedByName; }
        public Timestamp getUpdatedAt() { return updatedAt; }
    }

    public static MemoInfo loadMemo(Connection conn, int teamId) throws SQLException {

        String sql = "SELECT m.content, m.version, u.name, m.updated_at"
                + " FROM team_memo m"
                + " LEFT JOIN users u ON m.updated_by = u.user_id"
                + " WHERE m.team_id = ?";

        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, teamId);

            rs = pstmt.executeQuery();
            if (rs.next()) {
                String content = rs.getString("content");
                if (content == null) {
                    content = "";
                }
                return new MemoInfo(content, rs.getInt("version"),
                        rs.getString("name"), rs.getTimestamp("updated_at"));
            }
        } finally {
            if (rs != null) {
                rs.close();
            }
            if (pstmt != null) {
                pstmt.close();
            }
        }

        String insertSql = "INSERT IGNORE INTO team_memo (team_id, content, version) VALUES (?, '', 0)";
        PreparedStatement insertPstmt = null;
        try {
            insertPstmt = conn.prepareStatement(insertSql);
            insertPstmt.setInt(1, teamId);
            insertPstmt.executeUpdate();
        } finally {
            if (insertPstmt != null) {
                insertPstmt.close();
            }
        }
        return new MemoInfo("", 0, null, null);
    }

    public static boolean saveMemo(Connection conn, int teamId, String content,
                                   int myVersion, int userId) throws SQLException {

        // 흐름 [메모 4] WHERE version = ? : 내 번호가 최신일 때만 바뀜. 0줄이면 false → MemoPanel.handleConflict()
        String sql = "UPDATE team_memo"
                + " SET content = ?, version = version + 1, updated_by = ?, updated_at = NOW()"
                + " WHERE team_id = ? AND version = ?";

        PreparedStatement pstmt = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, content);
            if (userId > 0) {
                pstmt.setInt(2, userId);
            } else {
                pstmt.setNull(2, Types.INTEGER);
            }
            pstmt.setInt(3, teamId);
            pstmt.setInt(4, myVersion);
            return pstmt.executeUpdate() == 1;
        } finally {
            if (pstmt != null) {
                pstmt.close();
            }
        }
    }
}
