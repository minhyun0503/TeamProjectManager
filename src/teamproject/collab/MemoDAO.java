package teamproject.collab; // 이 파일이 속한 패키지

import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.PreparedStatement; // PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet; // ResultSet: SELECT 조회 결과
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.sql.Timestamp; // Timestamp: 날짜+시각 값
import java.sql.Types; // Types: SQL 자료형 상수(setNull에 사용)

// 팀 공동 메모장(team_memo 표)을 읽고 저장하는 클래스
//
// DB 메서드의 공통 모양 (KanbanDAO와 같음)
//  - try { 실행 } finally { 닫기 } : 오류가 나거나 return을 해도 finally에서 PreparedStatement · ResultSet을 닫는다.
//  - catch가 없는 이유: throws SQLException으로 오류를 호출한 화면(MemoPanel)으로 넘긴다.
public class MemoDAO { // 팀 메모장 DAO

    // 메모 한 개의 정보를 담는 상자 (밖에서는 MemoDAO.MemoInfo 라고 부른다)
    public static class MemoInfo { // 메모 하나를 담는 클래스 (MemoDAO.MemoInfo)
        private final String content;       // 메모 내용
        private final int version;          // 저장할 때마다 1씩 올라가는 번호
        private final String updatedByName; // 마지막으로 저장한 사람 이름 (없으면 null)
        private final Timestamp updatedAt;  // 마지막 저장 시각 (없으면 null)

        public MemoInfo(String content, int version, String updatedByName, Timestamp updatedAt) { // 생성자: 내용·번호·저장자·시각을 받아 저장
            this.content = content; // 받은 내용를 필드에 저장
            this.version = version; // 받은 메모 번호(version)를 필드에 저장
            this.updatedByName = updatedByName; // 받은 마지막 수정자 이름를 필드에 저장
            this.updatedAt = updatedAt; // 받은 수정 시각를 필드에 저장
        }

        public String getContent() { return content; } // 내용 값을 돌려주는 getter
        public int getVersion() { return version; } // 메모 번호(version) 값을 돌려주는 getter
        public String getUpdatedByName() { return updatedByName; } // 마지막 수정자 이름 값을 돌려주는 getter
        public Timestamp getUpdatedAt() { return updatedAt; } // 수정 시각 값을 돌려주는 getter
    }

    // 팀 메모를 읽어 온다. 아직 메모가 없으면 빈 메모를 하나 만든다.
    public static MemoInfo loadMemo(Connection conn, int teamId) throws SQLException { // 팀 메모를 읽는 메서드

        // users와 LEFT JOIN: 아직 아무도 저장하지 않았으면(updated_by가 NULL) 이름도 NULL
        String sql = "SELECT m.content, m.version, u.name, m.updated_at" // 가져올 칸: 내용·번호·저장자 이름·저장 시각
                + " FROM team_memo m" // team_memo 표에서
                + " LEFT JOIN users u ON m.updated_by = u.user_id" // users와 LEFT JOIN (저장자가 없어도 줄이 나옴)
                + " WHERE m.team_id = ?"; // 이 팀 메모만

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null; // rs: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql); // sql를 실행할 준비
            pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기

            rs = pstmt.executeQuery(); // SELECT 실행, 결과 받기
            if (rs.next()) { // 결과가 한 줄 있으면
                String content = rs.getString("content"); // 메모 내용
                if (content == null) { // 내용이 비어(null) 있으면
                    content = ""; // 빈 글자로 바꿈
                }
                return new MemoInfo(content, rs.getInt("version"), // 메모 객체를 만들어 반환
                        rs.getString("name"), rs.getTimestamp("updated_at")); // 저장자 이름과 저장 시각
            }
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (rs != null) { // rs를 만들었을 때만 닫음
                rs.close(); // 다 쓴 rs 닫기
            }
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }

        // 메모가 없으면 빈 메모를 만든다.
        // INSERT IGNORE: 두 사람이 동시에 만들려고 해도 오류 없이 하나만 생긴다.
        String insertSql = "INSERT IGNORE INTO team_memo (team_id, content, version) VALUES (?, '', 0)"; // 메모가 없으면 빈 메모를 만드는 SQL (중복이면 무시)
        PreparedStatement insertPstmt = null; // insertPstmt: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            insertPstmt = conn.prepareStatement(insertSql); // insertSql를 실행할 준비
            insertPstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기
            insertPstmt.executeUpdate(); // INSERT/UPDATE/DELETE 실행
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (insertPstmt != null) { // insertPstmt를 만들었을 때만 닫음
                insertPstmt.close(); // 다 쓴 insertPstmt 닫기
            }
        }
        return new MemoInfo("", 0, null, null); // 빈 메모 객체 반환
    }

    // 메모 저장. 내가 불러온 뒤로 아무도 저장하지 않았을 때만 성공(true)한다.
    // - WHERE version = ? : 내가 알고 있는 번호와 DB 번호가 같을 때만 바꾼다.
    // - 다른 사람이 먼저 저장했다면 번호가 이미 올라가 있어서 바뀌는 줄이 0개 → false
    public static boolean saveMemo(Connection conn, int teamId, String content, // 메모 저장 메서드: 성공하면 true
                                   int myVersion, int userId) throws SQLException { // 내가 아는 번호, 저장하는 사람 번호

        // 흐름 [메모 4] WHERE version = ? : 내 번호가 최신일 때만 바뀜. 0줄이면 false → MemoPanel.handleConflict()
        String sql = "UPDATE team_memo" // 메모를 바꾸는 SQL
                + " SET content = ?, version = version + 1, updated_by = ?, updated_at = NOW()" // 내용 바꾸고 번호 +1, 저장자·시각 기록
                + " WHERE team_id = ? AND version = ?"; // 내 번호가 DB 번호와 같을 때만 바뀜

        PreparedStatement pstmt = null; // pstmt: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql); // sql를 실행할 준비
            pstmt.setString(1, content); // 1번째 ?에 내용 넣기
            if (userId > 0) { // 로그인 정보가 있으면
                pstmt.setInt(2, userId); // 2번째 ?에 사용자 번호 넣기
            } else {
                pstmt.setNull(2, Types.INTEGER); // 로그인 정보가 없으면 작성자를 비워 둔다
            }
            pstmt.setInt(3, teamId); // 3번째 ?에 팀 번호 넣기
            pstmt.setInt(4, myVersion); // 4번째 ?에 myVersion 넣기
            return pstmt.executeUpdate() == 1; // executeUpdate(): 바뀐 줄 수를 돌려준다
        } finally { // 오류가 나도 반드시 실행되는 부분
            if (pstmt != null) { // pstmt를 만들었을 때만 닫음
                pstmt.close(); // 다 쓴 pstmt 닫기
            }
        }
    }
}
