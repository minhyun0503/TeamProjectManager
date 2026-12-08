package teamproject.task;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.DefaultTableModel;

public class TaskDAO {

    public static void showTasks(Connection conn)
            throws SQLException {

        String sql = """
                SELECT
                    tasks.task_id,
                    tasks.title,
                    users.name,
                    tasks.due_date,
                    tasks.status
                FROM tasks
                JOIN users
                    ON tasks.assignee_id = users.user_id
                ORDER BY tasks.task_id
                """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                System.out.println(
                        rs.getInt("task_id") + " | " +
                        rs.getString("title") + " | " +
                        rs.getString("name") + " | " +
                        rs.getDate("due_date") + " | " +
                        rs.getString("status")
                );
            }
        }
    }

    public static void loadTasks(
            Connection conn,
            DefaultTableModel tableModel,
            int teamId) throws SQLException {

        String sql = """
        SELECT
            tasks.task_id,
            tasks.title,
            users.name,
            tasks.due_date,
            tasks.status
        FROM tasks
        JOIN users
            ON tasks.assignee_id = users.user_id
        WHERE tasks.team_id = ?
        ORDER BY tasks.task_id
        """;

        tableModel.setRowCount(0);

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, teamId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {

                    Object[] row = {
                        rs.getInt("task_id"),
                        rs.getString("title"),
                        rs.getString("name"),
                        rs.getDate("due_date"),
                        rs.getString("status")
                    };

                    tableModel.addRow(row);
                }
            }
        }
    }

    public static final String STATUS_TODO = "할 일";
    public static final String STATUS_IN_PROGRESS = "진행 중";
    public static final String STATUS_DONE = "완료";
    public static final String[] STATUS_LIST = {STATUS_TODO, STATUS_IN_PROGRESS, STATUS_DONE};

    public static class Assignee {

        private final int userId;
        private final String name;

        public Assignee(int userId, String name) {
            this.userId = userId;
            this.name = name;
        }

        public int getUserId() { return userId; }
        public String getName() { return name; }

        @Override
        public String toString() { return name; }
    }

    public static class TaskInfo {

        private final int taskId;
        private final String title;
        private final String description;
        private final int assigneeId;
        private final String status;
        private final LocalDate dueDate;

        public TaskInfo(int taskId, String title, String description,
                        int assigneeId, String status, LocalDate dueDate) {
            this.taskId = taskId;
            this.title = title;
            this.description = description;
            this.assigneeId = assigneeId;
            this.status = status;
            this.dueDate = dueDate;
        }

        public int getTaskId() { return taskId; }
        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public int getAssigneeId() { return assigneeId; }
        public String getStatus() { return status; }
        public LocalDate getDueDate() { return dueDate; }
    }

    public static List<Assignee> getTeamMembers(Connection conn, int teamId)
            throws SQLException {

        String sql = """
                SELECT
                    users.user_id,
                    users.name
                FROM team_members
                JOIN users
                    ON team_members.user_id = users.user_id
                WHERE team_members.team_id = ?
                ORDER BY users.user_id
                """;

        List<Assignee> list = new ArrayList<>();

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, teamId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new Assignee(rs.getInt("user_id"), rs.getString("name")));
                }
            }
        }
        return list;
    }

    public static TaskInfo findTask(Connection conn, int taskId)
            throws SQLException {

        String sql = """
                SELECT
                    title,
                    description,
                    assignee_id,
                    status,
                    due_date
                FROM tasks
                WHERE task_id = ?
                """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, taskId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {
                    return null;
                }

                return new TaskInfo(
                        taskId,
                        rs.getString("title"),
                        rs.getString("description"),
                        rs.getInt("assignee_id"),
                        rs.getString("status"),
                        rs.getDate("due_date").toLocalDate()
                );
            }
        }
    }

    // 흐름 [업무 6] ? 6개에 값을 채워 INSERT 실행 → 다시 TaskFrame.registerTask()
    public static void insertTask(
            Connection conn,
            int teamId,
            String title,
            String description,
            int assigneeId,
            String status,
            LocalDate dueDate) throws SQLException {

        String sql = """
                INSERT INTO tasks (team_id, title, description, assignee_id, status, due_date)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, teamId);
            pstmt.setString(2, title);
            pstmt.setString(3, description);
            pstmt.setInt(4, assigneeId);
            pstmt.setString(5, status);
            pstmt.setDate(6, java.sql.Date.valueOf(dueDate));

            pstmt.executeUpdate();
        }
    }

    public static boolean updateTask(
            Connection conn,
            int taskId,
            String title,
            String description,
            int assigneeId,
            String status,
            LocalDate dueDate) throws SQLException {

        String sql = """
                UPDATE tasks
                SET title = ?, description = ?, assignee_id = ?, status = ?, due_date = ?
                WHERE task_id = ?
                """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, title);
            pstmt.setString(2, description);
            pstmt.setInt(3, assigneeId);
            pstmt.setString(4, status);
            pstmt.setDate(5, java.sql.Date.valueOf(dueDate));
            pstmt.setInt(6, taskId);

            return pstmt.executeUpdate() > 0;
        }
    }

    public static boolean updateTaskStatus(Connection conn, int taskId, String status)
            throws SQLException {

        String sql = "UPDATE tasks SET status = ? WHERE task_id = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, status);
            pstmt.setInt(2, taskId);
            return pstmt.executeUpdate() > 0;
        }
    }

    public static boolean deleteTask(Connection conn, int taskId)
            throws SQLException {

        String sql = "DELETE FROM tasks WHERE task_id = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, taskId);
            return pstmt.executeUpdate() > 0;
        }
    }
}
