package teamproject.progress; // 이 파일이 속한 패키지

import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.PreparedStatement; // PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet; // ResultSet: SELECT 조회 결과
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.sql.Date; // Date: 날짜 값
import java.time.LocalDate; // LocalDate: 날짜(년-월-일)

// [이*주 담당 2] 기존 DB에서 데이터를 읽습니다. DB 내용을 바꾸지는 않습니다.
public class InlineProgressDAO { // 진행률용 데이터를 읽는 DAO

    // 흐름 [업무 11] 팀원 목록, 업무 목록을 읽어 InlineProgressData에 담아 돌려줌
    public static InlineProgressData load(Connection conn, int teamId) throws SQLException { // 팀원·업무를 읽어 InlineProgressData로 돌려주는 메서드
        InlineProgressData data = new InlineProgressData(); // 결과를 담을 객체

        // 1. 이 팀에 소속된 사람을 가져옵니다.
        String memberSql = "SELECT u.user_id, u.name " // 팀원 조회 SQL
                + "FROM team_members m JOIN users u ON m.user_id = u.user_id " // team_members와 users JOIN
                + "WHERE m.team_id = ? ORDER BY u.user_id"; // 이 팀만, 번호 순

        // try 괄호 안에서 만든 조회 도구는 사용이 끝나면 자동으로 닫힙니다.
        // 전달받은 conn(DB 연결)은 다른 화면도 사용하므로 여기서 닫지 않습니다.
        try (PreparedStatement pstmt = conn.prepareStatement(memberSql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, teamId); // 첫 번째 ?에 팀 번호를 넣습니다.
            try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (자동으로 닫힘)
                while (rs.next()) { // 결과를 한 줄씩 읽음
                    int userId = rs.getInt("user_id"); // 사용자 번호
                    String name = rs.getString("name"); // 이름
                    data.getPeople().add(new InlineProgressData.Person(userId, name)); // Person 객체를 만들어 사람 목록에 추가
                }
            }
        }

        // 2. 이 팀의 업무를 가져옵니다. 다른 팀의 업무가 계산에 섞이지 않게 합니다.
        String taskSql = "SELECT t.assignee_id, t.status, t.due_date, u.name " // 업무 조회 SQL
                + "FROM tasks t LEFT JOIN users u ON t.assignee_id = u.user_id " // tasks와 users LEFT JOIN (담당자 없어도 나옴)
                + "WHERE t.team_id = ? ORDER BY t.task_id"; // 이 팀만, 업무 번호 순

        try (PreparedStatement pstmt = conn.prepareStatement(taskSql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기
            try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (자동으로 닫힘)
                while (rs.next()) { // 결과를 한 줄씩 읽음
                    int assigneeId = rs.getInt("assignee_id"); // 담당자 번호
                    String status = rs.getString("status"); // 상태
                    Date dbDate = rs.getDate("due_date"); // 마감일 (SQL 날짜)
                    LocalDate dueDate = null; // 마감일 변수 (없으면 null)
                    if (dbDate != null) { // 마감일이 있으면
                        dueDate = dbDate.toLocalDate(); // LocalDate로 변환
                    }
                    data.getTasks().add(new InlineProgressData.Task(assigneeId, status, dueDate)); // Task 객체를 만들어 업무 목록에 추가

                    // 팀에서 나갔지만 업무 담당자로 남은 사람도 선택할 수 있게 합니다.
                    boolean found = false; // 사람 목록에 있는지 표시
                    for (int i = 0; i < data.getPeople().size(); i++) { // 사람 목록을 하나씩
                        if (data.getPeople().get(i).getUserId() == assigneeId) { // 번호가 같으면
                            found = true; // 찾음
                            break; // 반복 끝냄
                        }
                    }
                    if (!found) { // 못 찾았으면
                        String name = rs.getString("name"); // 담당자 이름
                        if (name == null) { // 이름이 없으면
                            name = "담당자 정보 없음"; // 대신 글자
                        }
                        data.getPeople().add(new InlineProgressData.Person(assigneeId, name)); // 사람 목록에 추가
                    }
                }
            }
        }
        return data; // 다 채운 데이터 반환
    }
}
