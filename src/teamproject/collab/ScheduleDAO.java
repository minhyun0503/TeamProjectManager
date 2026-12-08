package teamproject.collab; // 이 파일이 속한 패키지

import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.Date; // Date: 날짜 값
import java.sql.PreparedStatement; // PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet; // ResultSet: SELECT 조회 결과
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.time.LocalDate; // LocalDate: 날짜(년-월-일)
import java.util.ArrayList; // ArrayList: 크기가 늘어나는 목록
import java.util.List; // List: 목록 인터페이스

// 일정(달력) 화면에 보여줄 업무 마감일을 읽어 오는 클래스
// 업무 관리에서 등록한 tasks 표를 SELECT로 읽기만 하고, 등록·수정·삭제는 하지 않는다.
// (업무 등록·수정·삭제는 업무 관리 담당의 TaskDAO가 한다)
//
// DB 메서드의 공통 모양 (KanbanDAO와 같음)
//  - try { 실행 } finally { 닫기 } : 오류가 나거나 return을 해도 finally에서 PreparedStatement · ResultSet을 닫는다.
//  - catch가 없는 이유: throws SQLException으로 오류를 호출한 화면(SchedulePanel)으로 넘긴다.
public class ScheduleDAO { // 일정(달력) 조회 DAO

    // 달력 한 칸에 표시할 업무 마감 하나 (밖에서는 ScheduleDAO.CalendarItem 이라고 부른다)
    public static class CalendarItem { // 달력 항목 하나를 담는 클래스 (ScheduleDAO.CalendarItem)
        private final LocalDate date; // 마감일 (달력에 표시할 날짜)
        private final String title; // 업무명
        private final String status; // 업무 상태 ("할 일" / "진행 중" / "완료")
        private final String assigneeName; // 담당자 이름

        public CalendarItem(LocalDate date, String title, String status, String assigneeName) { // 생성자: 값 4개를 받아 저장
            this.date = date; // 받은 마감일을 필드에 저장
            this.title = title; // 받은 업무명을 필드에 저장
            this.status = status; // 받은 상태를 필드에 저장
            this.assigneeName = assigneeName; // 받은 담당자 이름을 필드에 저장
        }

        public LocalDate getDate() { return date; } // 마감일을 돌려주는 getter
        public String getTitle() { return title; } // 업무명을 돌려주는 getter
        public String getStatus() { return status; } // 상태를 돌려주는 getter
        public String getAssigneeName() { return assigneeName; } // 담당자 이름을 돌려주는 getter

        // 마감일이 지났는데 완료가 아닌 업무인가? (달력에서 빨간색으로 표시)
        public boolean isOverdue() { // 지연 업무 여부
            return !"완료".equals(status) && date.isBefore(LocalDate.now()); // 미완료 + 마감일이 오늘보다 앞
        }
    }

    // 이번 달에 마감인 팀 업무를 읽는다 (first: 그 달 1일, last: 그 달 마지막 날)
    public static List<CalendarItem> loadMonthItems(Connection conn, int teamId, // 한 달치 업무 마감을 읽는 메서드
            LocalDate first, LocalDate last) throws SQLException { // 그 달 1일·마지막 날

        String sql = "SELECT t.title, t.status, t.due_date, u.name" // 가져올 칸: 업무명·상태·마감일·담당자 이름
                + " FROM tasks t" // tasks 표에서
                + " JOIN users u ON t.assignee_id = u.user_id" // users와 JOIN해서 담당자 이름 가져옴
                + " WHERE t.team_id = ? AND t.due_date BETWEEN ? AND ?" // 이 팀 업무 중 이번 달 마감만
                + " ORDER BY t.due_date, t.task_id"; // 마감일 순

        List<CalendarItem> items = new ArrayList<>(); // 항목을 담을 빈 목록

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null; // rs: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql); // sql를 실행할 준비
            pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호
            pstmt.setDate(2, Date.valueOf(first)); // 2번째 ?에 그 달 1일 (LocalDate → SQL 날짜)
            pstmt.setDate(3, Date.valueOf(last)); // 3번째 ?에 그 달 마지막 날

            // 흐름 [달력 3] SELECT 결과를 CalendarItem 객체로 만들어 돌려줌 → 다시 SchedulePanel.reload()
            rs = pstmt.executeQuery(); // SELECT 실행, 결과 받기
            while (rs.next()) { // 결과를 한 줄씩 읽음
                items.add(new CalendarItem( // 항목을 만들어 목록에 추가
                        rs.getDate("due_date").toLocalDate(), // 마감일 (LocalDate로 변환)
                        rs.getString("title"), // 업무명
                        rs.getString("status"), // 상태
                        rs.getString("name"))); // 담당자 이름
            }
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (rs != null) { // rs를 만들었을 때만 닫음
                rs.close(); // 다 쓴 rs 닫기
            }
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }
        return items; // 다 담은 목록 반환
    }
}
