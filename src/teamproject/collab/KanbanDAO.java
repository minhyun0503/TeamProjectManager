package teamproject.collab; // 이 파일이 속한 패키지

import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.PreparedStatement; // PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet; // ResultSet: SELECT 조회 결과
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.util.ArrayList; // ArrayList: 크기가 늘어나는 목록
import java.util.List; // List: 목록 인터페이스

// 칸반 보드에 보여줄 업무 카드를 읽어 오는 클래스
// 업무 등록 · 수정 · 상태 변경은 기존 TaskDAO를 그대로 사용한다.
//
// DB 메서드의 공통 모양
//  - PreparedStatement(SQL 실행)와 ResultSet(조회 결과)은 JDBC(java.sql)가 제공하는 객체로, 다 쓰면 close()로 닫는다.
//  - try { 실행 } finally { 닫기 } : 중간에 오류가 나거나 return을 해도 finally는 반드시 실행된다.
//  - catch가 없는 이유: 메서드에 throws SQLException이 있어서 오류를 호출한 화면(Panel)으로 넘기고,
//    화면 쪽 catch에서 안내창을 띄운다.
public class KanbanDAO { // 칸반 카드 읽기 DAO

    // 칸반 카드 한 장 = 업무 한 개
    // (클래스 안에 만든 static 클래스. 밖에서는 KanbanDAO.Card 라고 부른다)
    public static class Card { // 카드 한 장을 담는 클래스 (KanbanDAO.Card)
        private final int taskId; // 업무 번호
        private final String title; // 업무명
        private final String assigneeName; // 담당자 이름
        private final String dueDate; // 마감일 글자
        private final String status; // 상태

        public Card(int taskId, String title, String assigneeName, String dueDate, String status) { // 카드 생성자: 값 5개를 받아 저장
            this.taskId = taskId; // 받은 업무 번호를 필드에 저장
            this.title = title; // 받은 제목를 필드에 저장
            this.assigneeName = assigneeName; // 받은 담당자 이름를 필드에 저장
            this.dueDate = dueDate; // 받은 마감일를 필드에 저장
            this.status = status; // 받은 상태를 필드에 저장
        }

        public int getTaskId() { return taskId; } // 업무 번호 값을 돌려주는 getter
        public String getStatus() { return status; } // 상태 값을 돌려주는 getter

        // JList가 목록에 보여줄 글자: [마감일] 업무명 - 담당자
        @Override
        public String toString() { // JList가 목록에 보여 줄 글자
            return "[" + dueDate + "] " + title + " - " + assigneeName; // [마감일] 업무명 - 담당자
        }
    }

    // 팀의 업무를 마감일 순서로 읽어 온다
    public static List<Card> loadCards(Connection conn, int teamId) throws SQLException { // 팀 업무를 카드 목록으로 읽는 메서드

        String sql = "SELECT t.task_id, t.title, u.name, t.due_date, t.status" // 가져올 칸: 번호·업무명·담당자 이름·마감일·상태
                + " FROM tasks t" // tasks 표에서
                + " JOIN users u ON t.assignee_id = u.user_id" // users와 JOIN해서 담당자 이름 가져옴
                + " WHERE t.team_id = ?" // 이 팀 업무만
                + " ORDER BY t.due_date, t.task_id"; // 마감일 순 정렬

        List<Card> cards = new ArrayList<>(); // 카드를 담을 빈 목록

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null; // rs: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql); // sql를 실행할 준비
            pstmt.setInt(1, teamId); // 첫 번째 ?에 팀 번호

            // 흐름 [칸반 3] SELECT 결과를 Card 객체로 만들어 돌려줌 → 다시 KanbanPanel.reload()
            rs = pstmt.executeQuery(); // SELECT 실행, 결과 받기
            while (rs.next()) { // 조회 결과를 한 줄씩 읽는다
                cards.add(new Card( // 한 줄로 Card 객체를 만들어 목록에 추가
                        rs.getInt("task_id"), // 조회 결과에서 task_id 칸 값
                        rs.getString("title"), // 조회 결과에서 title 칸 값
                        rs.getString("name"), // 조회 결과에서 name 칸 값
                        rs.getDate("due_date").toString(), // 조회 결과에서 due_date 칸 값 (글자로 변환)
                        rs.getString("status"))); // 조회 결과에서 status 칸 값
            }
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (rs != null) { // rs를 만들었을 때만 닫음
                rs.close(); // 다 쓴 rs 닫기
            }
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }
        return cards; // 카드 목록 반환
    }
}
