package teamproject.collab;//이 파일이 속한 패키지

import java.sql.Connection;//Connection: DB 연결 객체
import java.sql.PreparedStatement;//PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet;//ResultSet: SELECT 조회 결과
import java.sql.SQLException;//SQLException: DB 관련 오류
import java.util.ArrayList;//ArrayList: 크기가 늘어나는 목록
import java.util.List;//List: 목록 인터페이스

public class BoardDAO {//포스트잇 보드 DAO

    public static final String[] COLORS = {"노랑", "분홍", "하늘", "연두"};//색 이름 4개 (선택 상자와 DB 저장값)

    public static List<BoardPost> loadPosts(Connection conn, int teamId) throws SQLException {//팀 포스트잇 목록을 읽는 메서드

        String sql = "SELECT p.post_id, p.user_id, u.name, p.content, p.color, p.likes, p.created_at"//가져올 칸: 번호·작성자·이름·내용·색·좋아요·시각
                + " FROM board_posts p"//board_posts 표에서
                + " JOIN users u ON p.user_id = u.user_id"//users와 JOIN해서 작성자 이름
                + " WHERE p.team_id = ?"//이 팀 글만
                + " ORDER BY p.post_id DESC";//최신 글 먼저

        List<BoardPost> posts = new ArrayList<>();//포스트잇을 담을 빈 목록

        PreparedStatement pstmt = null;//pstmt: finally에서 닫으려고 try 밖에 선언
        ResultSet rs = null;//rs: finally에서 닫으려고 try 밖에 선언
        try {//오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql);//sql를 실행할 준비
            pstmt.setInt(1, teamId);//1번째 ?에 팀 번호 넣기

            rs = pstmt.executeQuery();//SELECT 실행, 결과 받기
            while (rs.next()) {//결과를 한 줄씩 읽음
                posts.add(new BoardPost(//한 줄로 BoardPost 객체를 만들어 목록에 추가
                        rs.getInt("post_id"),//조회 결과에서 post_id 칸 값
                        rs.getInt("user_id"),//조회 결과에서 user_id 칸 값
                        rs.getString("name"),//조회 결과에서 name 칸 값
                        rs.getString("content"),//조회 결과에서 content 칸 값
                        rs.getString("color"),//조회 결과에서 color 칸 값
                        rs.getInt("likes"),//조회 결과에서 likes 칸 값
                        rs.getTimestamp("created_at")));//조회 결과에서 created_at 칸 값
            }
        } finally {//오류가 나도 반드시 실행되는 부분
            if (rs != null) {//rs를 만들었을 때만 닫음
                rs.close();//다 쓴 rs 닫기
            }
            if (pstmt != null) {//pstmt를 만들었을 때만 닫음
                pstmt.close();//다 쓴 pstmt 닫기
            }
        }
        return posts;//목록 반환
    }

    public static void insertPost(Connection conn, int teamId, int userId,//새 포스트잇 등록 메서드
                                  String content, String color) throws SQLException {//내용과 색

        String sql = "INSERT INTO board_posts (team_id, user_id, content, color) VALUES (?, ?, ?, ?)";//포스트잇 INSERT SQL (? 4개)

        PreparedStatement pstmt = null;//pstmt: finally에서 닫으려고 try 밖에 선언
        try {//오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql);//sql를 실행할 준비
            pstmt.setInt(1, teamId);//1번째 ?에 팀 번호 넣기
            pstmt.setInt(2, userId);//2번째 ?에 사용자 번호 넣기
            pstmt.setString(3, content);//3번째 ?에 내용 넣기
            pstmt.setString(4, color);//4번째 ?에 색 넣기
            pstmt.executeUpdate();//INSERT/UPDATE/DELETE 실행
        } finally {//오류가 나도 반드시 실행되는 부분
            if (pstmt != null) {//pstmt를 만들었을 때만 닫음
                pstmt.close();//다 쓴 pstmt 닫기
            }
        }
    }

    public static void likePost(Connection conn, int postId) throws SQLException {//좋아요 +1 메서드

        String sql = "UPDATE board_posts SET likes = likes + 1 WHERE post_id = ?";//DB에서 바로 1 더하기

        PreparedStatement pstmt = null;//pstmt: finally에서 닫으려고 try 밖에 선언
        try {//오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql);//sql를 실행할 준비
            pstmt.setInt(1, postId);//1번째 ?에 글 번호 넣기
            pstmt.executeUpdate();//INSERT/UPDATE/DELETE 실행
        } finally {//오류가 나도 반드시 실행되는 부분
            if (pstmt != null) {//pstmt를 만들었을 때만 닫음
                pstmt.close();//다 쓴 pstmt 닫기
            }
        }
    }

    public static boolean deletePost(Connection conn, int postId, int userId) throws SQLException {//포스트잇 삭제 메서드 (본인 글만)

        String sql = "DELETE FROM board_posts WHERE post_id = ? AND user_id = ?";//글 번호와 작성자가 둘 다 맞을 때만 삭제

        PreparedStatement pstmt = null;//pstmt: finally에서 닫으려고 try 밖에 선언
        try {//오류가 날 수 있는 코드 시작
            pstmt = conn.prepareStatement(sql);//sql를 실행할 준비
            pstmt.setInt(1, postId);//1번째 ?에 글 번호 넣기
            pstmt.setInt(2, userId);//2번째 ?에 사용자 번호 넣기
            return pstmt.executeUpdate() > 0;//바뀐 줄이 있으면 true
        } finally {//오류가 나도 반드시 실행되는 부분
            if (pstmt != null) {//pstmt를 만들었을 때만 닫음
                pstmt.close();//다 쓴 pstmt 닫기
            }
        }
    }
}
