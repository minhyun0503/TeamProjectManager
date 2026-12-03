package teamproject.collab;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// 칸반 보드에 보여줄 업무 카드를 읽어 오는 클래스
// 업무 등록 · 수정 · 상태 변경은 기존 TaskDAO를 그대로 사용한다.
//
// DB 메서드의 공통 모양
//  - PreparedStatement(SQL 실행)와 ResultSet(조회 결과)은 JDBC(java.sql)가 제공하는 객체로, 다 쓰면 close()로 닫는다.
//  - try { 실행 } finally { 닫기 } : 중간에 오류가 나거나 return을 해도 finally는 반드시 실행된다.
//  - catch가 없는 이유: 메서드에 throws SQLException이 있어서 오류를 호출한 화면(Panel)으로 넘기고,
//    화면 쪽 catch에서 안내창을 띄운다.
public class KanbanDAO {

    // 칸반 카드 한 장 = 업무 한 개
    // (클래스 안에 만든 static 클래스. 밖에서는 KanbanDAO.Card 라고 부른다)
    public static class Card {
        private final int taskId;
        private final String title;
        private final String assigneeName;
        private final String dueDate;
        private final String status;

        public Card(int taskId, String title, String assigneeName, String dueDate, String status) {
            this.taskId = taskId;
            this.title = title;
            this.assigneeName = assigneeName;
            this.dueDate = dueDate;
            this.status = status;
        }

        public int getTaskId() { return taskId; }
        public String getStatus() { return status; }

        // JList가 목록에 보여줄 글자: [마감일] 업무명 - 담당자
        @Override
        public String toString() {
            return "[" + dueDate + "] " + title + " - " + assigneeName;
        }
    }

    // 팀의 업무를 마감일 순서로 읽어 온다
    public static List<Card> loadCards(Connection conn, int teamId) throws SQLException {

        String sql = "SELECT t.task_id, t.title, u.name, t.due_date, t.status"
                + " FROM tasks t"
                + " JOIN users u ON t.assignee_id = u.user_id"
                + " WHERE t.team_id = ?"
                + " ORDER BY t.due_date, t.task_id";

        List<Card> cards = new ArrayList<>();

        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, teamId); // 첫 번째 ?에 팀 번호

            // 흐름 [칸반 3] SELECT 결과를 Card 객체로 만들어 돌려줌 → 다시 KanbanPanel.reload()
            rs = pstmt.executeQuery();
            while (rs.next()) { // 조회 결과를 한 줄씩 읽는다
                cards.add(new Card(
                        rs.getInt("task_id"),
                        rs.getString("title"),
                        rs.getString("name"),
                        rs.getDate("due_date").toString(),
                        rs.getString("status")));
            }
        } finally {
            if (rs != null) {
                rs.close();
            }
            if (pstmt != null) {
                pstmt.close();
            }
        }
        return cards;
    }
}
