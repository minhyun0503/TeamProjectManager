package teamproject.collab; // 이 파일이 속한 패키지

import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.Date; // Date: 날짜 값
import java.sql.PreparedStatement; // PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet; // ResultSet: SELECT 조회 결과
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.time.LocalDate; // LocalDate: 날짜(년-월-일)
import java.time.temporal.ChronoUnit; // ChronoUnit: 날짜 차이 계산 단위

import javax.swing.table.DefaultTableModel; // DefaultTableModel: 표 데이터

// 팀 일정(schedules 표)을 다루는 클래스
// schedules 표는 처음 DB 설계 때 만들어 두었고, 이 클래스로 화면과 연결한다.
//
// DB 메서드의 공통 모양 (KanbanDAO와 같음)
//  - try { 실행 } finally { 닫기 } : 오류가 나거나 return을 해도 finally에서 PreparedStatement · ResultSet을 닫는다.
//  - catch가 없는 이유: throws SQLException으로 오류를 호출한 화면(SchedulePanel)으로 넘긴다.
// LocalDate(java.time): 날짜(년-월-일)만 다루는 자바 클래스. ChronoUnit.DAYS.between(a, b)는 a부터 b까지 며칠인지 센다.
public class ScheduleDAO { // 팀 일정 DAO

    // 일정 하나의 정보를 담는 상자 (밖에서는 ScheduleDAO.ScheduleInfo 라고 부른다)
    public static class ScheduleInfo { // 일정 하나를 담는 클래스 (ScheduleDAO.ScheduleInfo)
        private final int scheduleId; // 일정 번호
        private final String title; // 일정명
        private final LocalDate startDate; // 시작일
        private final LocalDate endDate; // 종료일
        private final String memo; // 메모

        public ScheduleInfo(int scheduleId, String title, LocalDate startDate, // 생성자: 값 5개를 받아 저장
                            LocalDate endDate, String memo) { // 종료일과 메모
            this.scheduleId = scheduleId; // 받은 일정 번호를 필드에 저장
            this.title = title; // 받은 제목를 필드에 저장
            this.startDate = startDate; // 받은 시작일를 필드에 저장
            this.endDate = endDate; // 받은 종료일를 필드에 저장
            this.memo = memo; // 받은 메모를 필드에 저장
        }

        public int getScheduleId() { return scheduleId; } // 일정 번호 값을 돌려주는 getter
        public String getTitle() { return title; } // 제목 값을 돌려주는 getter
        public LocalDate getStartDate() { return startDate; } // 시작일 값을 돌려주는 getter
        public LocalDate getEndDate() { return endDate; } // 종료일 값을 돌려주는 getter
        public String getMemo() { return memo; } // 메모 값을 돌려주는 getter
    }

    // 팀 일정을 표(tableModel)에 채운다. 시작일이 빠른 순서
    public static void loadSchedules(Connection conn, DefaultTableModel tableModel, int teamId) // 팀 일정을 표에 채우는 메서드
            throws SQLException { // DB 오류는 화면으로 넘김

        String sql = "SELECT schedule_id, title, start_date, end_date, memo" // 가져올 칸: 번호·일정명·시작일·종료일·메모
                + " FROM schedules WHERE team_id = ? ORDER BY start_date, schedule_id"; // 이 팀 일정만, 시작일 순

        tableModel.setRowCount(0); // 기존 줄 모두 지우기

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null; // rs: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql); // sql를 실행할 준비
            pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기

            rs = pstmt.executeQuery(); // SELECT 실행, 결과 받기
            while (rs.next()) { // 결과를 한 줄씩 읽음
                LocalDate start = rs.getDate("start_date").toLocalDate(); // SQL 날짜 → LocalDate
                LocalDate end = rs.getDate("end_date").toLocalDate(); // 종료일 (LocalDate로 변환)
                String memo = rs.getString("memo"); // 메모

                tableModel.addRow(new Object[]{ // 표에 한 줄 추가 (칸 6개)
                        rs.getInt("schedule_id"), // 조회 결과에서 schedule_id 칸 값
                        rs.getString("title"), // 조회 결과에서 title 칸 값
                        start.toString(), // 시작일 글자
                        end.toString(), // 종료일 글자
                        // 흐름 [일정 5] 줄마다 dDayText()로 D-day 글자 계산
                        dDayText(start, end), // 남은 날짜 글자 계산
                        memo == null ? "" : memo // 메모가 null이면 빈 글자
                });
            }
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (rs != null) { // rs를 만들었을 때만 닫음
                rs.close(); // 다 쓴 rs 닫기
            }
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }
    }

    // 오늘 기준 남은 날짜 안내 글자
    //  시작 전: D-3 / 시작일 당일: D-DAY / 기간 안: 진행 중 / 끝난 뒤: 종료
    public static String dDayText(LocalDate start, LocalDate end) { // 남은 날짜 안내 글자를 만드는 메서드
        LocalDate today = LocalDate.now(); // 오늘 날짜

        if (today.isBefore(start)) { // 오늘이 시작일보다 앞이면
            long days = ChronoUnit.DAYS.between(today, start); // 오늘부터 시작일까지 며칠
            return "D-" + days; // D-남은 일수
        }
        if (today.isEqual(start)) { // 오늘이 시작일이면
            return "D-DAY"; // D-DAY
        }
        if (!today.isAfter(end)) { // 종료일이 아직 안 지났으면
            return "진행 중"; // 진행 중
        }
        return "종료"; // 종료일이 지났으면 종료
    }

    // 일정 하나 읽기 (없으면 null)
    public static ScheduleInfo findSchedule(Connection conn, int scheduleId) throws SQLException { // 번호로 일정 하나를 읽는 메서드

        String sql = "SELECT schedule_id, title, start_date, end_date, memo FROM schedules WHERE schedule_id = ?"; // 일정 하나 조회 SQL

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null; // rs: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql); // sql를 실행할 준비
            pstmt.setInt(1, scheduleId); // 1번째 ?에 일정 번호 넣기

            rs = pstmt.executeQuery(); // SELECT 실행, 결과 받기
            if (rs.next()) { // 결과가 한 줄 있으면
                return new ScheduleInfo( // 일정 객체를 만들어 반환
                        rs.getInt("schedule_id"), // 조회 결과에서 schedule_id 칸 값
                        rs.getString("title"), // 조회 결과에서 title 칸 값
                        rs.getDate("start_date").toLocalDate(), // 조회 결과에서 start_date 칸 값 (LocalDate로 변환)
                        rs.getDate("end_date").toLocalDate(), // 조회 결과에서 end_date 칸 값 (LocalDate로 변환)
                        rs.getString("memo")); // 조회 결과에서 memo 칸 값
            }
            return null; // 없으면 null 반환
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (rs != null) { // rs를 만들었을 때만 닫음
                rs.close(); // 다 쓴 rs 닫기
            }
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }
    }

    // 일정 등록
    public static void insertSchedule(Connection conn, int teamId, String title, // 일정 등록 메서드
                                      LocalDate start, LocalDate end, String memo) throws SQLException { // 시작일·종료일·메모

        String sql = "INSERT INTO schedules (team_id, title, start_date, end_date, memo) VALUES (?, ?, ?, ?, ?)"; // 일정 INSERT SQL (? 5개)

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql); // sql를 실행할 준비
            pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기
            pstmt.setString(2, title); // 2번째 ?에 제목 넣기
            pstmt.setDate(3, Date.valueOf(start)); // LocalDate → SQL 날짜
            pstmt.setDate(4, Date.valueOf(end)); // 4번째 ?에 Date.valueOf(end) 넣기
            pstmt.setString(5, memo); // 5번째 ?에 메모 넣기
            pstmt.executeUpdate(); // INSERT/UPDATE/DELETE 실행
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }
    }

    // 일정 수정
    public static boolean updateSchedule(Connection conn, int scheduleId, String title, // 일정 수정 메서드 (바뀌면 true)
                                         LocalDate start, LocalDate end, String memo) throws SQLException { // 시작일·종료일·메모

        String sql = "UPDATE schedules SET title = ?, start_date = ?, end_date = ?, memo = ? WHERE schedule_id = ?"; // 일정 UPDATE SQL

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql); // sql를 실행할 준비
            pstmt.setString(1, title); // 1번째 ?에 제목 넣기
            pstmt.setDate(2, Date.valueOf(start)); // 2번째 ?에 Date.valueOf(start) 넣기
            pstmt.setDate(3, Date.valueOf(end)); // 3번째 ?에 Date.valueOf(end) 넣기
            pstmt.setString(4, memo); // 4번째 ?에 메모 넣기
            pstmt.setInt(5, scheduleId); // 5번째 ?에 일정 번호 넣기
            return pstmt.executeUpdate() > 0; // 바뀐 줄이 있으면 true
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }
    }

    // 일정 삭제
    public static boolean deleteSchedule(Connection conn, int scheduleId) throws SQLException { // 일정 삭제 메서드

        String sql = "DELETE FROM schedules WHERE schedule_id = ?"; // 일정 DELETE SQL

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql); // sql를 실행할 준비
            pstmt.setInt(1, scheduleId); // 1번째 ?에 일정 번호 넣기
            return pstmt.executeUpdate() > 0; // 바뀐 줄이 있으면 true
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }
    }
}
