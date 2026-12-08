package teamproject.progress;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.time.LocalDate;

public class InlineProgressDAO {

    // 흐름 [업무 11] 팀원 목록, 업무 목록을 읽어 InlineProgressData에 담아 돌려줌
    public static InlineProgressData load(Connection conn, int teamId) throws SQLException {
        InlineProgressData data = new InlineProgressData();

        String memberSql = "SELECT u.user_id, u.name "
                + "FROM team_members m JOIN users u ON m.user_id = u.user_id "
                + "WHERE m.team_id = ? ORDER BY u.user_id";

        try (PreparedStatement pstmt = conn.prepareStatement(memberSql)) {
            pstmt.setInt(1, teamId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int userId = rs.getInt("user_id");
                    String name = rs.getString("name");
                    data.getPeople().add(new InlineProgressData.Person(userId, name));
                }
            }
        }

        String taskSql = "SELECT t.assignee_id, t.status, t.due_date, u.name "
                + "FROM tasks t LEFT JOIN users u ON t.assignee_id = u.user_id "
                + "WHERE t.team_id = ? ORDER BY t.task_id";

        try (PreparedStatement pstmt = conn.prepareStatement(taskSql)) {
            pstmt.setInt(1, teamId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int assigneeId = rs.getInt("assignee_id");
                    String status = rs.getString("status");
                    Date dbDate = rs.getDate("due_date");
                    LocalDate dueDate = null;
                    if (dbDate != null) {
                        dueDate = dbDate.toLocalDate();
                    }
                    data.getTasks().add(new InlineProgressData.Task(assigneeId, status, dueDate));

                    boolean found = false;
                    for (int i = 0; i < data.getPeople().size(); i++) {
                        if (data.getPeople().get(i).getUserId() == assigneeId) {
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        String name = rs.getString("name");
                        if (name == null) {
                            name = "담당자 정보 없음";
                        }
                        data.getPeople().add(new InlineProgressData.Person(assigneeId, name));
                    }
                }
            }
        }
        return data;
    }
}
