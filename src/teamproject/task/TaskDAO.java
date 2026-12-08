package teamproject.task;//이 파일이 속한 패키지

import java.sql.Connection;//Connection: DB 연결 객체
import java.sql.PreparedStatement;//PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet;//ResultSet: SELECT 조회 결과
import java.sql.SQLException;//SQLException: DB 관련 오류
import java.time.LocalDate;//[업무 관리 추가] 마감일(날짜) 처리
import java.util.ArrayList;//[업무 관리 추가] 담당자 목록 저장
import java.util.List;//[업무 관리 추가] 담당자 목록 저장
import javax.swing.table.DefaultTableModel;//DefaultTableModel: 표 데이터

public class TaskDAO {//데이터베이스 조회 및 관리 클래스

    public static void showTasks(Connection conn)//업무 목록을 콘솔에 출력하는 메서드 (처음 DB 확인용)
            throws SQLException {//DB 오류는 호출한 쪽으로 넘김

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

        try (PreparedStatement pstmt = conn.prepareStatement(sql);//SQL 준비와
             ResultSet rs = pstmt.executeQuery()) {//실행을 한 번에 (둘 다 자동으로 닫힘)

            while (rs.next()) {//결과를 한 줄씩 읽음
                System.out.println(//콘솔에 한 줄 출력
                        rs.getInt("task_id") + " | " +//업무 번호
                        rs.getString("title") + " | " +//업무명
                        rs.getString("name") + " | " +//담당자 이름
                        rs.getDate("due_date") + " | " +//마감일
                        rs.getString("status")//조회 결과에서 status 칸 값
                );
            }
        }
    }

    public static void loadTasks(//업무 목록을 표에 채우는 메서드
            Connection conn,//DB 연결
            DefaultTableModel tableModel,//표 데이터
            int teamId) throws SQLException {//팀 번호 [DB·공통 담당 추가: 팀별 조회] (오류는 호출한 쪽으로)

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

        tableModel.setRowCount(0);//표의 기존 줄을 모두 지움

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, teamId);//[DB·공통 담당 추가] 1번째 ?에 팀 번호 넣기 (? 를 채운 뒤에 실행해야 해서 executeQuery를 아래로 옮김)

            try (ResultSet rs = pstmt.executeQuery()) {//SELECT 실행 (자동으로 닫힘)
                while (rs.next()) {//결과를 한 줄씩 읽음

                    Object[] row = {//한 줄 값을 배열로
                        rs.getInt("task_id"),//조회 결과에서 task_id 칸 값
                        rs.getString("title"),//조회 결과에서 title 칸 값
                        rs.getString("name"),//조회 결과에서 name 칸 값
                        rs.getDate("due_date"),//조회 결과에서 due_date 칸 값
                        rs.getString("status")//조회 결과에서 status 칸 값
                    };

                    tableModel.addRow(row);//표에 한 줄 추가
                }
            }
        }
    }

    public static final String STATUS_TODO = "할 일";//상태 상수: 할 일
    public static final String STATUS_IN_PROGRESS = "진행 중";//상태 상수: 진행 중
    public static final String STATUS_DONE = "완료";//상태 상수: 완료
    public static final String[] STATUS_LIST = {STATUS_TODO, STATUS_IN_PROGRESS, STATUS_DONE};//상태 3개를 배열로 (칸반·선택 상자에서 사용)

    public static class Assignee {//담당자 한 명을 담는 클래스 (TaskDAO.Assignee)

        private final int userId;//users.user_id (DB에 저장할 때 사용)
        private final String name;//users.name (화면에 보여줄 이름)

        public Assignee(int userId, String name) {//생성자: 번호와 이름 저장
            this.userId = userId;//받은 사용자 번호를 필드에 저장
            this.name = name;//받은 이름를 필드에 저장
        }

        public int getUserId() { return userId; }//사용자 번호 값을 돌려주는 getter
        public String getName() { return name; }//이름 값을 돌려주는 getter

        @Override//부모 클래스(인터페이스)의 메서드를 다시 정의
        public String toString() { return name; }//선택 상자에 이름이 보이게
    }

    public static class TaskInfo {//업무 한 건을 담는 클래스 (TaskDAO.TaskInfo)

        private final int taskId;//업무 번호 (등록 전에는 0)
        private final String title;//업무명
        private final String description;//상세 설명
        private final int assigneeId;//담당자 회원 번호
        private final String status;//상태 ("할 일" / "진행 중" / "완료")
        private final LocalDate dueDate;//마감일

        public TaskInfo(int taskId, String title, String description,//생성자: 값 6개를 받아 저장
                        int assigneeId, String status, LocalDate dueDate) {//담당자·상태·마감일
            this.taskId = taskId;//받은 업무 번호를 필드에 저장
            this.title = title;//받은 제목를 필드에 저장
            this.description = description;//받은 설명를 필드에 저장
            this.assigneeId = assigneeId;//받은 담당자 번호를 필드에 저장
            this.status = status;//받은 상태를 필드에 저장
            this.dueDate = dueDate;//받은 마감일를 필드에 저장
        }

        public int getTaskId() { return taskId; }//업무 번호 값을 돌려주는 getter
        public String getTitle() { return title; }//제목 값을 돌려주는 getter
        public String getDescription() { return description; }//설명 값을 돌려주는 getter
        public int getAssigneeId() { return assigneeId; }//담당자 번호 값을 돌려주는 getter
        public String getStatus() { return status; }//상태 값을 돌려주는 getter
        public LocalDate getDueDate() { return dueDate; }//마감일 값을 돌려주는 getter
    }

    public static List<Assignee> getTeamMembers(Connection conn, int teamId)//팀원 목록(담당자 후보)을 읽는 메서드
            throws SQLException {//DB 오류는 호출한 쪽으로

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

        List<Assignee> list = new ArrayList<>();//팀원을 담을 빈 목록

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (자동으로 닫힘)

            pstmt.setInt(1, teamId);//1번째 ?에 팀 번호 넣기

            try (ResultSet rs = pstmt.executeQuery()) {//SELECT 실행 (자동으로 닫힘)
                while (rs.next()) {//결과를 한 줄씩 읽음
                    list.add(new Assignee(rs.getInt("user_id"), rs.getString("name")));//한 줄로 Assignee를 만들어 목록에 추가
                }
            }
        }
        return list;//목록 반환
    }

    public static TaskInfo findTask(Connection conn, int taskId)//업무 한 건을 읽는 메서드
            throws SQLException {//DB 오류는 호출한 쪽으로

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

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (자동으로 닫힘)

            pstmt.setInt(1, taskId);//1번째 ?에 업무 번호 넣기

            try (ResultSet rs = pstmt.executeQuery()) {//SELECT 실행 (자동으로 닫힘)

                if (!rs.next()) {//결과가 없으면
                    return null;//없으면 null 반환
                }

                return new TaskInfo(//TaskInfo 객체를 만들어 반환
                        taskId,//업무 번호
                        rs.getString("title"),//조회 결과에서 title 칸 값
                        rs.getString("description"),//TEXT 컬럼은 null일 수 있다
                        rs.getInt("assignee_id"),//조회 결과에서 assignee_id 칸 값
                        rs.getString("status"),//조회 결과에서 status 칸 값
                        rs.getDate("due_date").toLocalDate()//java.sql.Date -> LocalDate 변환
                );
            }
        }
    }

    // 흐름 [업무 6] ? 6개에 값을 채워 INSERT 실행 → 다시 TaskFrame.registerTask()
    public static void insertTask(//업무 등록 메서드
            Connection conn,//DB 연결
            int teamId,//팀 번호
            String title,//업무명
            String description,//설명
            int assigneeId,//담당자 번호
            String status,//상태
            LocalDate dueDate) throws SQLException {//마감일 (오류는 호출한 쪽으로)

        String sql = """
                INSERT INTO tasks (team_id, title, description, assignee_id, status, due_date)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (자동으로 닫힘)

            pstmt.setInt(1, teamId);//1번째 ?에 팀 번호 넣기
            pstmt.setString(2, title);//2번째 ?에 제목 넣기
            pstmt.setString(3, description);//3번째 ?에 설명 넣기
            pstmt.setInt(4, assigneeId);//4번째 ?에 담당자 번호 넣기
            pstmt.setString(5, status);//5번째 ?에 상태 넣기
            pstmt.setDate(6, java.sql.Date.valueOf(dueDate));//LocalDate -> java.sql.Date 변환

            pstmt.executeUpdate();//INSERT/UPDATE/DELETE 실행
        }
    }

    public static boolean updateTask(//업무 수정 메서드 (바뀌면 true)
            Connection conn,//DB 연결
            int taskId,//업무 번호
            String title,//업무명
            String description,//설명
            int assigneeId,//담당자 번호
            String status,//상태
            LocalDate dueDate) throws SQLException {//마감일 (오류는 호출한 쪽으로)

        String sql = """
                UPDATE tasks
                SET title = ?, description = ?, assignee_id = ?, status = ?, due_date = ?
                WHERE task_id = ?
                """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (자동으로 닫힘)

            pstmt.setString(1, title);//1번째 ?에 제목 넣기
            pstmt.setString(2, description);//2번째 ?에 설명 넣기
            pstmt.setInt(3, assigneeId);//3번째 ?에 담당자 번호 넣기
            pstmt.setString(4, status);//4번째 ?에 상태 넣기
            pstmt.setDate(5, java.sql.Date.valueOf(dueDate));//5번째 ?에 java.sql.Date.valueOf(dueDate) 넣기
            pstmt.setInt(6, taskId);//WHERE 조건: 어떤 업무를 수정할지

            return pstmt.executeUpdate() > 0;//바뀐 줄이 있으면 true
        }
    }

    public static boolean updateTaskStatus(Connection conn, int taskId, String status)//상태만 바꾸는 메서드 (칸반 보드에서도 사용)
            throws SQLException {//DB 오류는 호출한 쪽으로

        String sql = "UPDATE tasks SET status = ? WHERE task_id = ?";//상태 UPDATE SQL

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (자동으로 닫힘)
            pstmt.setString(1, status);//1번째 ?에 상태 넣기
            pstmt.setInt(2, taskId);//2번째 ?에 업무 번호 넣기
            return pstmt.executeUpdate() > 0;//바뀐 줄이 있으면 true
        }
    }

    public static boolean deleteTask(Connection conn, int taskId)//업무 삭제 메서드
            throws SQLException {//DB 오류는 호출한 쪽으로

        String sql = "DELETE FROM tasks WHERE task_id = ?";//업무 DELETE SQL

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, taskId);//1번째 ?에 업무 번호 넣기
            return pstmt.executeUpdate() > 0;//바뀐 줄이 있으면 true
        }
    }
}
