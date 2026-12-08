package teamproject.collab;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class KanbanDAO {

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

        @Override
        public String toString() {
            return "[" + dueDate + "] " + title + " - " + assigneeName;
        }
    }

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
            pstmt.setInt(1, teamId);

            // 흐름 [칸반 3] SELECT 결과를 Card 객체로 만들어 돌려줌 → 다시 KanbanPanel.reload()
            rs = pstmt.executeQuery();
            while (rs.next()) {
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
