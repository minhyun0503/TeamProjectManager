package teamproject.collab;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ScheduleDAO {

    public static class CalendarItem {
        private final LocalDate date;
        private final String title;
        private final String status;
        private final String assigneeName;

        public CalendarItem(LocalDate date, String title, String status, String assigneeName) {
            this.date = date;
            this.title = title;
            this.status = status;
            this.assigneeName = assigneeName;
        }

        public LocalDate getDate() { return date; }
        public String getTitle() { return title; }
        public String getStatus() { return status; }
        public String getAssigneeName() { return assigneeName; }

        public boolean isOverdue() {
            return !"완료".equals(status) && date.isBefore(LocalDate.now());
        }
    }

    public static List<CalendarItem> loadMonthItems(Connection conn, int teamId,
            LocalDate first, LocalDate last) throws SQLException {

        String sql = "SELECT t.title, t.status, t.due_date, u.name"
                + " FROM tasks t"
                + " JOIN users u ON t.assignee_id = u.user_id"
                + " WHERE t.team_id = ? AND t.due_date BETWEEN ? AND ?"
                + " ORDER BY t.due_date, t.task_id";

        List<CalendarItem> items = new ArrayList<>();

        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, teamId);
            pstmt.setDate(2, Date.valueOf(first));
            pstmt.setDate(3, Date.valueOf(last));

            // 흐름 [달력 3] SELECT 결과를 CalendarItem 객체로 만들어 돌려줌 → 다시 SchedulePanel.reload()
            rs = pstmt.executeQuery();
            while (rs.next()) {
                items.add(new CalendarItem(
                        rs.getDate("due_date").toLocalDate(),
                        rs.getString("title"),
                        rs.getString("status"),
                        rs.getString("name")));
            }
        } finally {
            if (rs != null) {
                rs.close();
            }
            if (pstmt != null) {
                pstmt.close();
            }
        }
        return items;
    }
}
