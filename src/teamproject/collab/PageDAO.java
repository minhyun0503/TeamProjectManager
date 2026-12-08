package teamproject.collab;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class PageDAO {

    public static class PageItem {
        private final int pageId;
        private final String title;

        public PageItem(int pageId, String title) {
            this.pageId = pageId;
            this.title = title;
        }

        public int getPageId() { return pageId; }

        @Override
        public String toString() {
            return title;
        }
    }

    public static class PageInfo {
        private final int pageId;
        private final String title;
        private final String content;
        private final String updatedByName;
        private final Timestamp updatedAt;

        public PageInfo(int pageId, String title, String content,
                        String updatedByName, Timestamp updatedAt) {
            this.pageId = pageId;
            this.title = title;
            this.content = content;
            this.updatedByName = updatedByName;
            this.updatedAt = updatedAt;
        }

        public int getPageId() { return pageId; }
        public String getTitle() { return title; }
        public String getContent() { return content; }
        public String getUpdatedByName() { return updatedByName; }
        public Timestamp getUpdatedAt() { return updatedAt; }
    }

    public static List<PageItem> listPages(Connection conn, int teamId) throws SQLException {

        String sql = "SELECT page_id, title FROM pages WHERE team_id = ? ORDER BY updated_at DESC, page_id DESC";
        List<PageItem> list = new ArrayList<>();

        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, teamId);

            rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(new PageItem(rs.getInt("page_id"), rs.getString("title")));
            }
        } finally {
            if (rs != null) {
                rs.close();
            }
            if (pstmt != null) {
                pstmt.close();
            }
        }
        return list;
    }

    public static PageInfo findPage(Connection conn, int pageId) throws SQLException {

        String sql = "SELECT p.page_id, p.title, p.content, u.name, p.updated_at"
                + " FROM pages p"
                + " LEFT JOIN users u ON p.updated_by = u.user_id"
                + " WHERE p.page_id = ?";

        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, pageId);

            rs = pstmt.executeQuery();
            if (rs.next()) {
                String content = rs.getString("content");
                return new PageInfo(rs.getInt("page_id"), rs.getString("title"),
                        content == null ? "" : content,
                        rs.getString("name"), rs.getTimestamp("updated_at"));
            }
            return null;
        } finally {
            if (rs != null) {
                rs.close();
            }
            if (pstmt != null) {
                pstmt.close();
            }
        }
    }

    public static int insertPage(Connection conn, int teamId, String title,
                                 String content, int userId) throws SQLException {

        String sql = "INSERT INTO pages (team_id, title, content, updated_by, updated_at)"
                + " VALUES (?, ?, ?, ?, NOW())";

        PreparedStatement pstmt = null;
        ResultSet keys = null;
        try {
            pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            pstmt.setInt(1, teamId);
            pstmt.setString(2, title);
            pstmt.setString(3, content);
            setUser(pstmt, 4, userId);
            pstmt.executeUpdate();

            keys = pstmt.getGeneratedKeys();
            if (keys.next()) {
                return keys.getInt(1);
            }
        } finally {
            if (keys != null) {
                keys.close();
            }
            if (pstmt != null) {
                pstmt.close();
            }
        }
        return 0;
    }

    public static boolean updatePage(Connection conn, int pageId, String title,
                                     String content, int userId) throws SQLException {

        String sql = "UPDATE pages SET title = ?, content = ?, updated_by = ?, updated_at = NOW()"
                + " WHERE page_id = ?";

        PreparedStatement pstmt = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, title);
            pstmt.setString(2, content);
            setUser(pstmt, 3, userId);
            pstmt.setInt(4, pageId);
            return pstmt.executeUpdate() > 0;
        } finally {
            if (pstmt != null) {
                pstmt.close();
            }
        }
    }

    public static boolean deletePage(Connection conn, int pageId) throws SQLException {

        String sql = "DELETE FROM pages WHERE page_id = ?";

        PreparedStatement pstmt = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, pageId);
            return pstmt.executeUpdate() > 0;
        } finally {
            if (pstmt != null) {
                pstmt.close();
            }
        }
    }

    private static void setUser(PreparedStatement pstmt, int index, int userId) throws SQLException {
        if (userId > 0) {
            pstmt.setInt(index, userId);
        } else {
            pstmt.setNull(index, Types.INTEGER);
        }
    }
}
