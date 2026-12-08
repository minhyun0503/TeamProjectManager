package teamproject.collab;//이 파일이 속한 패키지

import java.sql.Connection;//Connection: DB 연결 객체
import java.sql.Date;//Date: SQL 날짜 값
import java.sql.PreparedStatement;//PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet;//ResultSet: SELECT 조회 결과
import java.sql.SQLException;//SQLException: DB 관련 오류
import java.time.LocalDate;//LocalDate: 날짜(년-월-일)
import java.util.ArrayList;//ArrayList: 크기가 늘어나는 목록
import java.util.List;//List: 목록 인터페이스

public class ScheduleDAO {//일정(달력) 조회 DAO

    public static List<CalendarItem> loadMonthItems(Connection conn, int teamId,//한 달치 업무 마감을 읽는 메서드
            LocalDate first, LocalDate last) throws SQLException {//그 달 1일·마지막 날

        String sql = "SELECT t.title, t.status, t.due_date, u.name"//가져올 칸: 업무명·상태·마감일·담당자 이름
                + " FROM tasks t"//tasks 표에서
                + " JOIN users u ON t.assignee_id = u.user_id"//users와 JOIN해서 담당자 이름 가져옴
                + " WHERE t.team_id = ? AND t.due_date BETWEEN ? AND ?"//이 팀 업무 중 이번 달 마감만
                + " ORDER BY t.due_date, t.task_id";//마감일 순

        List<CalendarItem> items = new ArrayList<>();//항목을 담을 빈 목록

        PreparedStatement pstmt = null;//pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null;//rs: finally에서 닫으려고 try 밖에 선언
        try {//오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql);//sql를 실행할 준비
            pstmt.setInt(1, teamId);//1번째 ?에 팀 번호
            pstmt.setDate(2, Date.valueOf(first));//2번째 ?에 그 달 1일 (LocalDate → SQL 날짜)
            pstmt.setDate(3, Date.valueOf(last));//3번째 ?에 그 달 마지막 날

            rs = pstmt.executeQuery();//SELECT 실행, 결과 받기
            while (rs.next()) {//결과를 한 줄씩 읽음
                items.add(new CalendarItem(//항목을 만들어 목록에 추가
                        rs.getDate("due_date").toLocalDate(),//마감일 (SQL 날짜 → LocalDate)
                        rs.getString("title"),//업무명
                        rs.getString("status"),//상태
                        rs.getString("name")));//담당자 이름
            }
        } finally {//오류가 나도 반드시 실행되는 부분
            if (rs != null) {//rs를 만들었을 때만 닫음
                rs.close();//다 쓴 rs 닫기
            }
            if (pstmt != null) {//pstmt를 만들었을 때만 닫음
                pstmt.close();//다 쓴 pstmt 닫기
            }
        }
        return items;//다 담은 목록 반환
    }
}
