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

// 문서 페이지(pages 표)를 다루는 클래스 (노션의 페이지처럼 제목 + 긴 본문)
//
// DB 메서드의 공통 모양 (KanbanDAO와 같음)
//  - try { 실행 } finally { 닫기 } : 오류가 나거나 return을 해도 finally에서 PreparedStatement · ResultSet을 닫는다.
//  - catch가 없는 이유: throws SQLException으로 오류를 호출한 화면(PagePanel)으로 넘긴다.
public class PageDAO {

    // 왼쪽 목록에 보여줄 페이지 (번호 + 제목). 밖에서는 PageDAO.PageItem 이라고 부른다
    public static class PageItem {
        private final int pageId;
        private final String title;

        public PageItem(int pageId, String title) {
            this.pageId = pageId;
            this.title = title;
        }

        public int getPageId() { return pageId; }

        // JList는 목록에 toString()의 결과를 보여준다
        @Override
        public String toString() {
            return title;
        }
    }

    // 페이지 하나의 전체 내용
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

    // 팀의 페이지 목록 (최근에 고친 페이지가 위로)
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

    // 페이지 하나 읽기 (없으면 null)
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

    // 새 페이지 만들기. 새로 생긴 page_id를 돌려준다.
    public static int insertPage(Connection conn, int teamId, String title,
                                 String content, int userId) throws SQLException {

        String sql = "INSERT INTO pages (team_id, title, content, updated_by, updated_at)"
                + " VALUES (?, ?, ?, ?, NOW())";

        PreparedStatement pstmt = null;
        ResultSet keys = null;
        try {
            // RETURN_GENERATED_KEYS: AUTO_INCREMENT로 만들어진 번호를 돌려받겠다는 뜻
            pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            pstmt.setInt(1, teamId);
            pstmt.setString(2, title);
            pstmt.setString(3, content);
            setUser(pstmt, 4, userId);
            pstmt.executeUpdate();

            keys = pstmt.getGeneratedKeys(); // 새로 만들어진 번호(page_id)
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

    // 페이지 저장 (제목 · 본문 · 수정자 · 수정 시각)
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

    // 페이지 삭제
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

    // 작성자 번호 넣기: 로그인 정보가 없으면(0) 비워 둔다(NULL)
    private static void setUser(PreparedStatement pstmt, int index, int userId) throws SQLException {
        if (userId > 0) {
            pstmt.setInt(index, userId);
        } else {
            pstmt.setNull(index, Types.INTEGER);
        }
    }
}
