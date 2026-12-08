package teamproject.task; // 이 파일이 속한 패키지

import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.PreparedStatement; // PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet; // ResultSet: SELECT 조회 결과
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.time.LocalDate;      // [업무 관리 추가] 마감일(날짜) 처리
import java.util.ArrayList;      // [업무 관리 추가] 담당자 목록 저장
import java.util.List;           // [업무 관리 추가] 담당자 목록 저장
import javax.swing.table.DefaultTableModel; // DefaultTableModel: 표 데이터

// 이 파일에서 자주 나오는 문법
//  - """ ... """ : 텍스트 블록(Java 15부터). 여러 줄 문자열을 + 없이 그대로 쓰는 방법 (긴 SQL을 보기 좋게 쓰려고 사용)
//  - try (자원 선언) { } : try-with-resources. 괄호 안에서 만든 PreparedStatement · ResultSet을 블록이 끝나면 자동으로 close()
//    (try { } finally { 객체.close(); } 로 직접 닫는 것과 같은 뜻)
//  - public static class : 클래스 안에 만든 작은 클래스(정적 중첩 클래스). 밖에서는 TaskDAO.TaskInfo 처럼 부른다
public class TaskDAO {//데이터베이스 조회 및 관리 클래스

    // 데이터베이스에 저장된 업무 목록 조회 메서드
    public static void showTasks(Connection conn) // 업무 목록을 콘솔에 출력하는 메서드 (처음 DB 확인용)
            throws SQLException { // DB 오류는 호출한 쪽으로 넘김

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
                """;//SQL DB와 소통할때 사용할 문자열(코드) / 이렇게 보내면 해당데이터를 알수있음.

        // SQL 실행 및 결과 가져오기
        try (PreparedStatement pstmt = conn.prepareStatement(sql); // SQL 준비와
             ResultSet rs = pstmt.executeQuery()) { // 실행을 한 번에 (둘 다 자동으로 닫힘)
        	//PreparedStatement : SQL을 준비하고 실행하는 객체의 자료형 (JDBC)
    		//prepareStatement(sql): 실행할 SQL을 준비하는 메서드
        	//executeQuery() : psmt를 실행 후 결과반환 하는 메서드
        	//ResultSet: SQL 조회 결과 보관하는 인터페이스

            // 조회된 업무를 한 줄씩 출력
            while (rs.next()) { // 결과를 한 줄씩 읽음
                System.out.println( // 콘솔에 한 줄 출력
                        rs.getInt("task_id") + " | " + // 업무 번호
                        rs.getString("title") + " | " + // 업무명
                        rs.getString("name") + " | " + // 담당자 이름
                        rs.getDate("due_date") + " | " + // 마감일
                        rs.getString("status") // 조회 결과에서 status 칸 값
                );
            }
        }
    }

    // 조회한 업무 데이터를 GUI 표에 추가
    public static void loadTasks( // 업무 목록을 표에 채우는 메서드
            Connection conn, // DB 연결
            DefaultTableModel tableModel, // 표 데이터
            int teamId) throws SQLException { // 팀 번호 [DB·공통 담당 추가: 팀별 조회] (오류는 호출한 쪽으로)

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
        """; //SQL DB와 소통할때 사용할 문자열(코드) [DB·공통 담당 추가: WHERE tasks.team_id = ? 로 이 팀 업무만]

        // TaskFrame에서 만든 tableModle 초기화 (해당 파일에서도 값은 0이지만 한번더)
        tableModel.setRowCount(0); // 표의 기존 줄을 모두 지움

        // SQL 실행 및 업무 데이터 조회
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, teamId); // [DB·공통 담당 추가] 1번째 ?에 팀 번호 넣기 (? 를 채운 뒤에 실행해야 해서 executeQuery를 아래로 옮김)

            try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (자동으로 닫힘)
                while (rs.next()) { // 결과를 한 줄씩 읽음

                    Object[] row = { // 한 줄 값을 배열로
                        rs.getInt("task_id"), // 조회 결과에서 task_id 칸 값
                        rs.getString("title"), // 조회 결과에서 title 칸 값
                        rs.getString("name"), // 조회 결과에서 name 칸 값
                        rs.getDate("due_date"), // 조회 결과에서 due_date 칸 값
                        rs.getString("status") // 조회 결과에서 status 칸 값
                    };

                    // 조회한 업무를 표의 행에 추가
                    tableModel.addRow(row); // 표에 한 줄 추가
                }
            }
        }
    }

    // ================================================================
    // [업무 관리 추가] 업무 등록 · 수정 · 삭제 · 완료 처리
    //  - MemberDAO와 같은 방식(static 메서드 + Connection을 매개변수로 전달)으로 작성
    //  - 모든 SQL은 PreparedStatement(?)를 사용해서 SQL 인젝션을 막는다.
    // ================================================================

    // 업무 상태로 사용하는 값 (tasks.status 컬럼에 저장되는 문자열)
    // schema.sql의 기본값 '할 일', 샘플 데이터의 '완료'와 같은 표기를 사용한다.
    // 진행률 담당(완료 개수 / 전체 개수 계산)도 STATUS_DONE을 가져다 쓰면 오타를 막을 수 있다.
    public static final String STATUS_TODO = "할 일"; // 상태 상수: 할 일
    public static final String STATUS_IN_PROGRESS = "진행 중"; // 상태 상수: 진행 중
    public static final String STATUS_DONE = "완료"; // 상태 상수: 완료
    public static final String[] STATUS_LIST = {STATUS_TODO, STATUS_IN_PROGRESS, STATUS_DONE}; // 상태 3개를 배열로 (칸반·선택 상자에서 사용)

    // 담당자 선택 상자(JComboBox)에 넣을 팀원 한 명의 정보 (회원 번호 + 이름)
    public static class Assignee { // 담당자 한 명을 담는 클래스 (TaskDAO.Assignee)

        private final int userId;   // users.user_id (DB에 저장할 때 사용)
        private final String name;  // users.name (화면에 보여줄 이름)

        public Assignee(int userId, String name) { // 생성자: 번호와 이름 저장
            this.userId = userId; // 받은 사용자 번호를 필드에 저장
            this.name = name; // 받은 이름를 필드에 저장
        }

        public int getUserId() { return userId; } // 사용자 번호 값을 돌려주는 getter
        public String getName() { return name; } // 이름 값을 돌려주는 getter

        // 콤보박스에 번호가 아니라 이름이 보이도록 한다
        @Override
        public String toString() { return name; } // 선택 상자에 이름이 보이게
    }

    // 업무 한 건의 상세 정보 (수정 화면에 기존 내용을 채우거나, 입력한 내용을 전달하는 용도)
    public static class TaskInfo { // 업무 한 건을 담는 클래스 (TaskDAO.TaskInfo)

        private final int taskId;          // 업무 번호 (등록 전에는 0)
        private final String title;        // 업무명
        private final String description;  // 상세 설명
        private final int assigneeId;      // 담당자 회원 번호
        private final String status;       // 상태 ("할 일" / "진행 중" / "완료")
        private final LocalDate dueDate;   // 마감일

        public TaskInfo(int taskId, String title, String description, // 생성자: 값 6개를 받아 저장
                        int assigneeId, String status, LocalDate dueDate) { // 담당자·상태·마감일
            this.taskId = taskId; // 받은 업무 번호를 필드에 저장
            this.title = title; // 받은 제목를 필드에 저장
            this.description = description; // 받은 설명를 필드에 저장
            this.assigneeId = assigneeId; // 받은 담당자 번호를 필드에 저장
            this.status = status; // 받은 상태를 필드에 저장
            this.dueDate = dueDate; // 받은 마감일를 필드에 저장
        }

        public int getTaskId() { return taskId; } // 업무 번호 값을 돌려주는 getter
        public String getTitle() { return title; } // 제목 값을 돌려주는 getter
        public String getDescription() { return description; } // 설명 값을 돌려주는 getter
        public int getAssigneeId() { return assigneeId; } // 담당자 번호 값을 돌려주는 getter
        public String getStatus() { return status; } // 상태 값을 돌려주는 getter
        public LocalDate getDueDate() { return dueDate; } // 마감일 값을 돌려주는 getter
    }

    // 담당자 선택 목록용: 해당 팀에 소속된 팀원 목록 조회
    public static List<Assignee> getTeamMembers(Connection conn, int teamId) // 팀원 목록(담당자 후보)을 읽는 메서드
            throws SQLException { // DB 오류는 호출한 쪽으로

        // team_members(팀 소속)와 users(사용자)를 user_id로 연결해서 이름을 가져온다
        String sql = """
                SELECT
                    users.user_id,
                    users.name
                FROM team_members
                JOIN users
                    ON team_members.user_id = users.user_id
                WHERE team_members.team_id = ?
                ORDER BY users.user_id
                """; // SQL 끝

        List<Assignee> list = new ArrayList<>(); // 팀원을 담을 빈 목록

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)

            // ? 자리에 조회할 팀 번호 입력
            pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기

            try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (자동으로 닫힘)
                while (rs.next()) { // 결과를 한 줄씩 읽음
                    // 조회된 팀원 한 명을 목록에 추가
                    list.add(new Assignee(rs.getInt("user_id"), rs.getString("name"))); // 한 줄로 Assignee를 만들어 목록에 추가
                }
            }
        }
        return list; // 목록 반환
    }

    // 업무 한 건 조회 (수정 화면에 기존 내용을 채울 때 사용). 없으면 null 반환
    public static TaskInfo findTask(Connection conn, int taskId) // 업무 한 건을 읽는 메서드
            throws SQLException { // DB 오류는 호출한 쪽으로

        String sql = """
                SELECT
                    title,
                    description,
                    assignee_id,
                    status,
                    due_date
                FROM tasks
                WHERE task_id = ?
                """; // SQL 끝

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)

            pstmt.setInt(1, taskId); // 1번째 ?에 업무 번호 넣기

            try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (자동으로 닫힘)

                // 조회된 줄이 없으면(이미 삭제된 업무) null 반환
                if (!rs.next()) { // 결과가 없으면
                    return null; // 없으면 null 반환
                }

                return new TaskInfo( // TaskInfo 객체를 만들어 반환
                        taskId, // 업무 번호
                        rs.getString("title"), // 조회 결과에서 title 칸 값
                        rs.getString("description"), // TEXT 컬럼은 null일 수 있다
                        rs.getInt("assignee_id"), // 조회 결과에서 assignee_id 칸 값
                        rs.getString("status"), // 조회 결과에서 status 칸 값
                        rs.getDate("due_date").toLocalDate() // java.sql.Date -> LocalDate 변환
                );
            }
        }
    }

    // 새 업무를 데이터베이스에 등록하는 메서드
    // 흐름 [업무 6] ? 6개에 값을 채워 INSERT 실행 → 다시 TaskFrame.registerTask()
    public static void insertTask( // 업무 등록 메서드
            Connection conn, // DB 연결
            int teamId, // 팀 번호
            String title, // 업무명
            String description, // 설명
            int assigneeId, // 담당자 번호
            String status, // 상태
            LocalDate dueDate) throws SQLException { // 마감일 (오류는 호출한 쪽으로)

        // tasks 테이블에 업무를 저장하는 SQL
        String sql = """
                INSERT INTO tasks (team_id, title, description, assignee_id, status, due_date)
                VALUES (?, ?, ?, ?, ?, ?)
                """; // SQL 끝

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)

            // ? 자리에 순서대로 값 입력
            pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기
            pstmt.setString(2, title); // 2번째 ?에 제목 넣기
            pstmt.setString(3, description); // 3번째 ?에 설명 넣기
            pstmt.setInt(4, assigneeId); // 4번째 ?에 담당자 번호 넣기
            pstmt.setString(5, status); // 5번째 ?에 상태 넣기
            pstmt.setDate(6, java.sql.Date.valueOf(dueDate)); // LocalDate -> java.sql.Date 변환

            // INSERT / UPDATE / DELETE는 executeUpdate()로 실행
            pstmt.executeUpdate(); // INSERT/UPDATE/DELETE 실행
        }
    }

    // 기존 업무의 내용을 수정하는 메서드 (업무명, 설명, 담당자, 상태, 마감일)
    // 반환값: 수정된 줄이 있으면 true, 이미 삭제된 업무라 수정할 줄이 없으면 false
    public static boolean updateTask( // 업무 수정 메서드 (바뀌면 true)
            Connection conn, // DB 연결
            int taskId, // 업무 번호
            String title, // 업무명
            String description, // 설명
            int assigneeId, // 담당자 번호
            String status, // 상태
            LocalDate dueDate) throws SQLException { // 마감일 (오류는 호출한 쪽으로)

        String sql = """
                UPDATE tasks
                SET title = ?, description = ?, assignee_id = ?, status = ?, due_date = ?
                WHERE task_id = ?
                """; // SQL 끝

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)

            pstmt.setString(1, title); // 1번째 ?에 제목 넣기
            pstmt.setString(2, description); // 2번째 ?에 설명 넣기
            pstmt.setInt(3, assigneeId); // 3번째 ?에 담당자 번호 넣기
            pstmt.setString(4, status); // 4번째 ?에 상태 넣기
            pstmt.setDate(5, java.sql.Date.valueOf(dueDate)); // 5번째 ?에 java.sql.Date.valueOf(dueDate) 넣기
            pstmt.setInt(6, taskId); // WHERE 조건: 어떤 업무를 수정할지

            // executeUpdate()는 영향받은 줄 수를 돌려준다
            return pstmt.executeUpdate() > 0; // 바뀐 줄이 있으면 true
        }
    }

    // 업무 상태만 바꾸는 메서드 (예: 완료 처리 버튼)
    public static boolean updateTaskStatus(Connection conn, int taskId, String status) // 상태만 바꾸는 메서드 (칸반 보드에서도 사용)
            throws SQLException { // DB 오류는 호출한 쪽으로

        String sql = "UPDATE tasks SET status = ? WHERE task_id = ?"; // 상태 UPDATE SQL

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setString(1, status); // 1번째 ?에 상태 넣기
            pstmt.setInt(2, taskId); // 2번째 ?에 업무 번호 넣기
            return pstmt.executeUpdate() > 0; // 바뀐 줄이 있으면 true
        }
    }

    // 업무 삭제 메서드. 삭제된 줄이 있으면 true
    public static boolean deleteTask(Connection conn, int taskId) // 업무 삭제 메서드
            throws SQLException { // DB 오류는 호출한 쪽으로

        String sql = "DELETE FROM tasks WHERE task_id = ?"; // 업무 DELETE SQL

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, taskId); // 1번째 ?에 업무 번호 넣기
            return pstmt.executeUpdate() > 0; // 바뀐 줄이 있으면 true
        }
    }
}
