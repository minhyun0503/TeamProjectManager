package teamproject.common; // 이 파일이 속한 패키지

import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.sql.Statement; // Statement: 고정된 SQL을 실행하는 객체
import teamproject.material.MaterialDAO; // 자료·대시보드 담당 MaterialDAO 클래스를 쓰려고 가져옴

// 협업 기능(메모장 · 포스트잇 보드 · 문서)에 필요한 DB 표를 준비하는 클래스
// - 프로그램을 켤 때 MainFrame에서 한 번 호출한다.
// - CREATE TABLE IF NOT EXISTS 라서 표가 이미 있으면 아무것도 바꾸지 않는다.
// - 같은 SQL이 db/collab_update.sql 에도 있어서 Workbench로 직접 실행해도 된다.
// Statement(JDBC): ?가 없는 고정된 SQL을 실행하는 객체. 다 쓰면 close()로 닫는다.
public class CollabSchema { // 협업 표 준비 클래스

    // ① 팀 공동 메모장: 팀마다 메모 1개
    //    version: 저장할 때마다 1씩 올라가는 번호 (다른 사람이 먼저 저장했는지 확인용)
    private static final String CREATE_TEAM_MEMO = // 팀 메모장 표 만드는 SQL
            "CREATE TABLE IF NOT EXISTS team_memo (" // 표가 없을 때만 만듦
            + " team_id    INT PRIMARY KEY," // 팀 번호 (기본키: 팀마다 메모 1개)
            + " content    TEXT," // 메모 내용
            + " version    INT NOT NULL DEFAULT 0," // 저장할 때마다 1씩 오르는 번호
            + " updated_by INT NULL," // 마지막 저장한 사람
            + " updated_at DATETIME NULL," // 마지막 저장 시각
            + " FOREIGN KEY (team_id) REFERENCES teams(team_id)," // teams 표에 있는 팀 번호만 허용
            + " FOREIGN KEY (updated_by) REFERENCES users(user_id)" // users 표에 있는 사람만 허용
            + ")"; // SQL 끝

    // ② 포스트잇 보드(패들렛 스타일): 팀원이 붙이는 짧은 메모 카드
    private static final String CREATE_BOARD_POSTS = // 포스트잇 표 만드는 SQL
            "CREATE TABLE IF NOT EXISTS board_posts (" // 표가 없을 때만 만듦
            + " post_id    INT AUTO_INCREMENT PRIMARY KEY," // 글 번호 (자동 증가)
            + " team_id    INT NOT NULL," // 팀 번호
            + " user_id    INT NOT NULL," // 작성자 번호
            + " content    VARCHAR(500) NOT NULL," // 내용 (최대 500자)
            + " color      VARCHAR(20) NOT NULL DEFAULT '노랑'," // 색 (기본 노랑)
            + " likes      INT NOT NULL DEFAULT 0," // 좋아요 수 (기본 0)
            + " created_at DATETIME DEFAULT CURRENT_TIMESTAMP," // 작성 시각 (자동 기록)
            + " FOREIGN KEY (team_id) REFERENCES teams(team_id)," // teams 표에 있는 팀만 허용
            + " FOREIGN KEY (user_id) REFERENCES users(user_id)" // users 표에 있는 사람만 허용
            + ")"; // SQL 끝

    // ③ 문서 페이지(노션 스타일): 회의록 · 기획서 같은 긴 글
    private static final String CREATE_PAGES = // 문서 페이지 표 만드는 SQL
            "CREATE TABLE IF NOT EXISTS pages (" // 표가 없을 때만 만듦
            + " page_id    INT AUTO_INCREMENT PRIMARY KEY," // 페이지 번호 (자동 증가)
            + " team_id    INT NOT NULL," // 팀 번호
            + " title      VARCHAR(100) NOT NULL," // 제목 (최대 100자)
            + " content    TEXT," // 본문
            + " updated_by INT NULL," // 마지막 수정자
            + " updated_at DATETIME DEFAULT CURRENT_TIMESTAMP," // 마지막 수정 시각
            + " FOREIGN KEY (team_id) REFERENCES teams(team_id)," // teams 표에 있는 팀만 허용
            + " FOREIGN KEY (updated_by) REFERENCES users(user_id)" // users 표에 있는 사람만 허용
            + ")"; // SQL 끝

    // 표 3개를 차례대로 만든다 (이미 있으면 건너뜀)
    // catch가 없는 이유: throws SQLException으로 오류를 MainFrame에 넘기고, MainFrame이 안내창을 띄운다.
    public static void prepare(Connection conn) throws SQLException { // 표 3개 준비 (오류는 MainFrame으로 넘김)
        String[] sqlList = {CREATE_TEAM_MEMO, CREATE_BOARD_POSTS, CREATE_PAGES}; // 실행할 SQL 3개를 배열로

        Statement stmt = null; // stmt: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            stmt = conn.createStatement(); // Statement 객체 생성
            // 흐름 [시작 13] 표 3개를 CREATE TABLE IF NOT EXISTS로 만듦 → 다시 MainFrame
            for (String sql : sqlList) { // SQL을 하나씩 꺼내서
                stmt.executeUpdate(sql); // 실행
            }
        } finally { // 오류가 나도 반드시 실행되는 부분
            // 오류가 나도 finally는 실행되므로 여기서 닫는다
            if (stmt != null) { // stmt를 만들었을 때만 닫음
                stmt.close(); // 다 쓴 stmt 닫기
            }
        }

        fixMaterials(conn); // 자료 표 정리
    }

    // 자료 관리 코드(MaterialDAO)는 링크를 url 칸에 저장하고 올린 사람(uploader_id)을 넣지 않는다.
    // 처음 설계한 materials 표와 달라서 등록이 실패하므로, 표를 자료 관리 코드에 맞춰 준다.
    // 이 메서드는 오류를 밖으로 넘기지 않고(throws 없음) 안에서 catch로 처리한다.
    private static void fixMaterials(Connection conn) { // 자료 표를 자료 관리 코드에 맞춤

        // 1. url 칸이 없으면 추가 (MaterialDAO에 원래 있던 기능)
        MaterialDAO.createTableIfNotExist(conn); // [자료·대시보드 담당] MaterialDAO.createTableIfNotExist() 호출

        Statement stmt = null; // stmt: finally에서 닫으려고 try 밖에 선언
        try { // 오류가 날 수 있는 코드 시작
            stmt = conn.createStatement(); // Statement 객체 생성

            // 2. 올린 사람을 비워도 등록되게 변경 (이미 바뀌었으면 그대로)
            try { // 오류가 날 수 있는 코드 시작
                stmt.executeUpdate("ALTER TABLE materials MODIFY uploader_id INT NULL"); // 올린 사람 칸을 비워도 되게 변경
            } catch (SQLException e) { // DB 오류가 나면 여기로 옴
                // uploader_id 칸이 없는 DB라면 할 일이 없으므로 무시
            }

            // 3. 예전 link_url 칸의 링크를 새 url 칸으로 복사 (비어 있는 것만)
            try { // 오류가 날 수 있는 코드 시작
                stmt.executeUpdate("UPDATE materials SET url = link_url" // 예전 link_url 값을 url 칸으로 복사
                        + " WHERE (url IS NULL OR url = '') AND link_url IS NOT NULL"); // url이 비어 있는 줄만
            } catch (SQLException e) { // DB 오류가 나면 여기로 옴
                // link_url 칸이 없는 DB라면 옮길 것이 없으므로 무시
            }

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            // 자료 표 정리에 실패해도 다른 기능은 쓸 수 있으므로 프로그램은 계속 진행
        } finally { // 오류가 나도 반드시 실행되는 부분
            // close()도 SQLException을 던질 수 있어서 try-catch로 한 번 더 감싼다
            if (stmt != null) { // stmt를 만들었을 때만 닫음
                try { // 오류가 날 수 있는 코드 시작
                    stmt.close(); // 다 쓴 stmt 닫기
                } catch (SQLException e) { // DB 오류가 나면 여기로 옴
                    // 닫다가 난 오류도 무시하고 계속 진행
                }
            }
        }
    }
}
