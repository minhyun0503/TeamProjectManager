package teamproject.collab;//이 파일이 속한 패키지

import java.sql.Connection;//Connection: DB 연결 객체
import java.sql.PreparedStatement;//PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet;//ResultSet: SELECT 조회 결과
import java.sql.SQLException;//SQLException: DB 관련 오류
import java.sql.Statement;//Statement: 고정된 SQL을 실행하는 객체
import java.sql.Types;//Types: SQL 자료형 상수(setNull에 사용)
import java.util.ArrayList;//ArrayList: 크기가 늘어나는 목록
import java.util.List;//List: 목록 인터페이스

public class PageDAO {//문서 페이지 DAO

    public static List<PageItem> listPages(Connection conn, int teamId) throws SQLException {//팀 페이지 목록을 읽는 메서드

        String sql = "SELECT page_id, title FROM pages WHERE team_id = ? ORDER BY updated_at DESC, page_id DESC";//최근에 고친 페이지가 위로 오게 조회
        List<PageItem> list = new ArrayList<>();//페이지를 담을 빈 목록

        PreparedStatement pstmt = null;//pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null;//rs: finally에서 닫으려고 try 밖에 선언
        try {//오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql);//sql를 실행할 준비
            pstmt.setInt(1, teamId);//1번째 ?에 팀 번호 넣기

            rs = pstmt.executeQuery();//SELECT 실행, 결과 받기
            while (rs.next()) {//결과를 한 줄씩 읽음
                list.add(new PageItem(rs.getInt("page_id"), rs.getString("title")));//한 줄로 PageItem을 만들어 목록에 추가
            }
        } finally {//오류가 나도 반드시 실행되는 부분
            if (rs != null) {//rs를 만들었을 때만 닫음
                rs.close();//다 쓴 rs 닫기
            }
            if (pstmt != null) {//pstmt를 만들었을 때만 닫음
                pstmt.close();//다 쓴 pstmt 닫기
            }
        }
        return list;//목록 반환
    }

    public static PageInfo findPage(Connection conn, int pageId) throws SQLException {//페이지 하나를 읽는 메서드

        String sql = "SELECT p.page_id, p.title, p.content, u.name, p.updated_at"//가져올 칸: 번호·제목·본문·수정자 이름·시각
                + " FROM pages p"//pages 표에서
                + " LEFT JOIN users u ON p.updated_by = u.user_id"//users와 LEFT JOIN (수정자가 없어도 나옴)
                + " WHERE p.page_id = ?";//이 페이지만

        PreparedStatement pstmt = null;//pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null;//rs: finally에서 닫으려고 try 밖에 선언
        try {//오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql);//sql를 실행할 준비
            pstmt.setInt(1, pageId);//1번째 ?에 페이지 번호 넣기

            rs = pstmt.executeQuery();//SELECT 실행, 결과 받기
            if (rs.next()) {//결과가 한 줄 있으면
                String content = rs.getString("content");//본문
                return new PageInfo(rs.getInt("page_id"), rs.getString("title"),//페이지 객체를 만들어 반환
                        content == null ? "" : content,//본문이 null이면 빈 글자
                        rs.getString("name"), rs.getTimestamp("updated_at"));//수정자 이름과 시각
            }
            return null;//없으면 null 반환
        } finally {//오류가 나도 반드시 실행되는 부분
            if (rs != null) {//rs를 만들었을 때만 닫음
                rs.close();//다 쓴 rs 닫기
            }
            if (pstmt != null) {//pstmt를 만들었을 때만 닫음
                pstmt.close();//다 쓴 pstmt 닫기
            }
        }
    }

    public static int insertPage(Connection conn, int teamId, String title,//새 페이지 만들기 (새 번호 반환)
                                 String content, int userId) throws SQLException {//본문과 작성자 번호

        String sql = "INSERT INTO pages (team_id, title, content, updated_by, updated_at)"//페이지 INSERT SQL
                + " VALUES (?, ?, ?, ?, NOW())";//수정 시각은 지금(NOW)

        PreparedStatement pstmt = null;//pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet keys = null;//keys: finally에서 닫으려고 try 밖에 선언
        try {//오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);//SQL 준비 + 새로 만든 번호를 돌려받도록 설정
            pstmt.setInt(1, teamId);//1번째 ?에 팀 번호 넣기
            pstmt.setString(2, title);//2번째 ?에 제목 넣기
            pstmt.setString(3, content);//3번째 ?에 내용 넣기
            setUser(pstmt, 4, userId);//4번째 ?에 작성자 (없으면 NULL)
            pstmt.executeUpdate();//INSERT/UPDATE/DELETE 실행

            keys = pstmt.getGeneratedKeys();//새로 만들어진 번호(page_id)
            if (keys.next()) {//새 번호가 있으면
                return keys.getInt(1);//새 번호 반환
            }
        } finally {//오류가 나도 반드시 실행되는 부분
            if (keys != null) {//keys를 만들었을 때만 닫음
                keys.close();//다 쓴 keys 닫기
            }
            if (pstmt != null) {//pstmt를 만들었을 때만 닫음
                pstmt.close();//다 쓴 pstmt 닫기
            }
        }
        return 0;//못 받았으면 0
    }

    public static boolean updatePage(Connection conn, int pageId, String title,//페이지 저장 메서드 (바뀌면 true)
                                     String content, int userId) throws SQLException {//본문과 수정자 번호

        String sql = "UPDATE pages SET title = ?, content = ?, updated_by = ?, updated_at = NOW()"//제목·본문·수정자·시각을 바꾸는 SQL
                + " WHERE page_id = ?";//이 페이지만

        PreparedStatement pstmt = null;//pstmt: finally에서 닫으려고 try 밖에 선언
        try {//오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql);//sql를 실행할 준비
            pstmt.setString(1, title);//1번째 ?에 제목 넣기
            pstmt.setString(2, content);//2번째 ?에 내용 넣기
            setUser(pstmt, 3, userId);//3번째 ?에 수정자 (없으면 NULL)
            pstmt.setInt(4, pageId);//4번째 ?에 페이지 번호 넣기
            return pstmt.executeUpdate() > 0;//바뀐 줄이 있으면 true
        } finally {//오류가 나도 반드시 실행되는 부분
            if (pstmt != null) {//pstmt를 만들었을 때만 닫음
                pstmt.close();//다 쓴 pstmt 닫기
            }
        }
    }

    public static boolean deletePage(Connection conn, int pageId) throws SQLException {//페이지 삭제 메서드

        String sql = "DELETE FROM pages WHERE page_id = ?";//페이지 DELETE SQL

        PreparedStatement pstmt = null;//pstmt: finally에서 닫으려고 try 밖에 선언
        try {//오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql);//sql를 실행할 준비
            pstmt.setInt(1, pageId);//1번째 ?에 페이지 번호 넣기
            return pstmt.executeUpdate() > 0;//바뀐 줄이 있으면 true
        } finally {//오류가 나도 반드시 실행되는 부분
            if (pstmt != null) {//pstmt를 만들었을 때만 닫음
                pstmt.close();//다 쓴 pstmt 닫기
            }
        }
    }

    private static void setUser(PreparedStatement pstmt, int index, int userId) throws SQLException {//작성자 번호 넣기 도우미
        if (userId > 0) {//로그인 정보가 있으면
            pstmt.setInt(index, userId);//번호 넣기
        } else {//위 조건이 아니면
            pstmt.setNull(index, Types.INTEGER);//값이 없으면 NULL을 넣음
        }
    }
}
