package teamproject.common; // 이 파일이 속한 패키지

import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.PreparedStatement; // PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet; // ResultSet: SELECT 조회 결과
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.util.ArrayList; // ArrayList: 크기가 늘어나는 목록
import java.util.List; // List: 목록 인터페이스

// 팀(teams 표)을 다루는 클래스
//  - 새 팀 만들기: 처음 쓰는 사람이 "내 계정 + 새 팀"을 한 번에 만든다 (만든 사람이 팀장)
//  - 내 팀 찾기: 로그인한 사람이 속한 팀 목록을 읽는다 (MainFrame에서 팀 번호를 정할 때 사용)
//
// 새 팀 만들기는 표 3개에 차례대로 INSERT 한다 (팀원 등록 MemberDAO.insertMember와 같은 트랜잭션 방식)
//   users(내 계정) → teams(새 팀, 팀장 = 나) → team_members(나를 '팀장'으로 소속)
//  - teams.leader_id가 users를 참조하므로 users를 먼저 넣어야 한다 (외래키 순서)
//  - setAutoCommit(false) → 3개 모두 성공하면 commit(), 하나라도 실패하면 rollback()으로 전부 취소
public class TeamDAO { // 팀 DAO

    // 팀 하나의 정보 (밖에서는 TeamDAO.TeamInfo 라고 부른다)
    public static class TeamInfo { // 팀 하나를 담는 클래스 (TeamDAO.TeamInfo)
        private final int teamId; // 팀 번호
        private final String teamName; // 팀 이름

        public TeamInfo(int teamId, String teamName) { // 생성자: 값 2개를 받아 저장
            this.teamId = teamId; // 받은 팀 번호를 필드에 저장
            this.teamName = teamName; // 받은 팀 이름을 필드에 저장
        }

        public int getTeamId() { return teamId; } // 팀 번호를 돌려주는 getter
        public String getTeamName() { return teamName; } // 팀 이름을 돌려주는 getter

        // 팀 선택창(목록)에 보여줄 글자
        @Override
        public String toString() { // 선택창이 목록에 보여 줄 글자
            return teamName + " (" + teamId + "번 팀)"; // 예) 자바프로그래밍 3조 (1번 팀)
        }
    }

    // 로그인한 사람(userId)이 속한 팀 목록 (팀 번호 순)
    public static List<TeamInfo> findMyTeams(Connection conn, int userId) throws SQLException { // 내 팀 목록 읽기

        String sql = "SELECT t.team_id, t.team_name" // 가져올 칸: 팀 번호·팀 이름
                + " FROM team_members m" // team_members 표에서
                + " JOIN teams t ON m.team_id = t.team_id" // teams와 JOIN해서 팀 이름 가져옴
                + " WHERE m.user_id = ?" // 내가 속한 팀만
                + " ORDER BY t.team_id"; // 팀 번호 순

        List<TeamInfo> teams = new ArrayList<>(); // 팀을 담을 빈 목록

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null; // rs: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql); // sql를 실행할 준비
            pstmt.setInt(1, userId); // 1번째 ?에 사용자 번호

            rs = pstmt.executeQuery(); // SELECT 실행, 결과 받기
            while (rs.next()) { // 결과를 한 줄씩 읽음
                teams.add(new TeamInfo(rs.getInt("team_id"), rs.getString("team_name"))); // 팀 하나를 목록에 추가
            }
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (rs != null) { // rs를 만들었을 때만 닫음
                rs.close(); // 다 쓴 rs 닫기
            }
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }
        return teams; // 팀 목록 반환
    }

    // 이미 쓰고 있는 아이디인가? (users.login_id는 UNIQUE라서 같은 아이디는 저장되지 않는다)
    public static boolean loginIdExists(Connection conn, String loginId) throws SQLException { // 아이디 중복 확인

        String sql = "SELECT COUNT(*) FROM users WHERE login_id = ?"; // 같은 아이디 개수 세기

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null; // rs: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql); // sql를 실행할 준비
            pstmt.setString(1, loginId); // 1번째 ?에 아이디

            rs = pstmt.executeQuery(); // SELECT 실행, 결과 받기
            rs.next(); // COUNT(*)는 항상 한 줄이 나온다
            return rs.getInt(1) > 0; // 1번째 칸(개수)이 0보다 크면 이미 있음
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (rs != null) { // rs를 만들었을 때만 닫음
                rs.close(); // 다 쓴 rs 닫기
            }
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }
    }

    // 내 계정 + 새 팀을 한 번에 만든다. 성공하면 새 팀 번호를 돌려준다
    public static int createTeamWithLeader(Connection conn, // 새 팀 만들기 메서드
            String teamName, String description, // 팀 이름·설명
            String loginId, String password, String name) throws SQLException { // 팀장(나)의 아이디·비밀번호·이름

        String memberSql = "INSERT INTO team_members (team_id, user_id, role) VALUES (?, ?, '팀장')"; // ③ 소속 INSERT

        boolean originalAutoCommit = conn.getAutoCommit(); // 원래 자동 저장 설정 기억
        try { // 오류가 날 수 있는 코드 시작
            // 흐름 [팀 만들기 4] 트랜잭션 시작: users → teams → team_members → commit()
            conn.setAutoCommit(false); // 자동 저장 끄기 (트랜잭션 시작)

            int userId = insertUser(conn, loginId, password, name); // ① 계정 INSERT → 새 사용자 번호
            int teamId = insertTeam(conn, teamName, description, userId); // ② 팀 INSERT → 새 팀 번호 (팀장 = 방금 만든 사용자)

            PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
            try { // 오류가 날 수 있는 코드 시작
                pstmt = conn.prepareStatement(memberSql); // ③ 소속 SQL 준비
                pstmt.setInt(1, teamId); // 1번째 ?에 새 팀 번호
                pstmt.setInt(2, userId); // 2번째 ?에 새 사용자 번호
                pstmt.executeUpdate(); // INSERT 실행
            } finally { // 오류가 나도 반드시 실행되는 부분
                if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                    pstmt.close(); // 다 쓴 pstmt 닫기
                }
            }

            conn.commit(); // 3개 모두 성공 → 한 번에 저장
            return teamId; // 새 팀 번호 반환
        } catch (SQLException e) { // 하나라도 실패하면 여기로 옴
            conn.rollback(); // 지금까지 넣은 것 전부 취소
            throw e; // 오류는 화면(TeamCreateDialog)으로 넘겨서 안내
        } finally { // 오류가 나도 반드시 실행되는 부분
            conn.setAutoCommit(originalAutoCommit); // 자동 저장 설정을 원래대로
        }
    }

    // ① 계정 INSERT 후 자동으로 만들어진 user_id(AUTO_INCREMENT)를 돌려준다 (학번 칸에도 아이디를 넣음)
    private static int insertUser(Connection conn, String loginId, String password, String name) throws SQLException { // 계정 INSERT

        String sql = "INSERT INTO users (login_id, password, name, student_no) VALUES (?, ?, ?, ?)"; // 계정 INSERT SQL

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null; // rs: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS); // 새 번호를 돌려받게 준비
            pstmt.setString(1, loginId); // 1번째 ?에 아이디
            pstmt.setString(2, password); // 2번째 ?에 비밀번호
            pstmt.setString(3, name); // 3번째 ?에 이름
            pstmt.setString(4, loginId); // 4번째 ?에 학번 (아이디 = 학번)
            pstmt.executeUpdate(); // INSERT 실행

            rs = pstmt.getGeneratedKeys(); // 자동으로 만들어진 번호 받기
            rs.next(); // 번호가 한 줄 들어 있음
            return rs.getInt(1); // 새 사용자 번호 반환
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (rs != null) { // rs를 만들었을 때만 닫음
                rs.close(); // 다 쓴 rs 닫기
            }
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }
    }

    // ② 팀 INSERT 후 자동으로 만들어진 team_id를 돌려준다
    private static int insertTeam(Connection conn, String teamName, String description, int leaderId) throws SQLException { // 팀 INSERT

        String sql = "INSERT INTO teams (team_name, description, leader_id) VALUES (?, ?, ?)"; // 팀 INSERT SQL

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null; // rs: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS); // 새 번호를 돌려받게 준비
            pstmt.setString(1, teamName); // 1번째 ?에 팀 이름
            pstmt.setString(2, description); // 2번째 ?에 팀 설명
            pstmt.setInt(3, leaderId); // 3번째 ?에 팀장 번호
            pstmt.executeUpdate(); // INSERT 실행

            rs = pstmt.getGeneratedKeys(); // 자동으로 만들어진 번호 받기
            rs.next(); // 번호가 한 줄 들어 있음
            return rs.getInt(1); // 새 팀 번호 반환
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (rs != null) { // rs를 만들었을 때만 닫음
                rs.close(); // 다 쓴 rs 닫기
            }
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }
    }
}
