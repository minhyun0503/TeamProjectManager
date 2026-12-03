	package teamproject.member; // 이 파일이 속한 패키지

	// 데이터베이스 관련 클래스
	import java.sql.Connection; // Connection: DB 연결 객체
	import java.sql.PreparedStatement; // PreparedStatement: ?를 채워 SQL을 실행하는 객체
	import java.sql.ResultSet; // ResultSet: SELECT 조회 결과
	import java.sql.SQLException; // SQLException: DB 관련 오류

	// GUI 표 데이터 관리 클래스
	import javax.swing.table.DefaultTableModel; // DefaultTableModel: 표 데이터

	// 이 파일에서 자주 나오는 문법
	//  - """ ... """ : 텍스트 블록(Java 15부터). 여러 줄 문자열을 + 없이 그대로 쓰는 방법 (긴 SQL을 보기 좋게 쓰려고 사용)
	//  - try (자원 선언) { } : try-with-resources. 괄호 안에서 만든 PreparedStatement · ResultSet을 블록이 끝나면 자동으로 close()
	//  - setAutoCommit(false) → commit() / rollback() : 여러 SQL을 하나의 작업(트랜잭션)으로 묶는 JDBC 기능.
	//    모두 성공하면 commit()으로 저장하고, 하나라도 실패하면 rollback()으로 전부 취소한다
	public class MemberDAO {// 팀원 데이터 조회 및 관리 클래스

	    // 데이터베이스에서 팀원 목록을 가져와 GUI 표에 표시하는 메서드
	    public static void loadMembers( // 팀원 목록을 표에 채우는 메서드
	            Connection conn, // DB 연결
	            DefaultTableModel tableModel, // 표 데이터
	            int teamId) throws SQLException { // 팀 번호 (오류는 화면으로 넘김)

	        // users와 team_members 테이블을 user_id로 연결
	        String sql = """
	                SELECT
	                    users.user_id,
	                    users.login_id,
	                    users.name,
	                    users.student_no,
	                    team_members.role,
	                    team_members.joined_at
	                FROM team_members
	                JOIN users
	                    ON team_members.user_id = users.user_id
	                WHERE team_members.team_id = ?
	                ORDER BY users.user_id
	                """; // SQL 끝

	        // 기존 표에 들어 있는 데이터 삭제
	        tableModel.setRowCount(0); // 표의 기존 줄을 모두 지움

	        // SQL 준비 및 실행
	        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)

	            // ? 자리에 조회할 팀 번호 입력
	            pstmt.setInt(1, teamId); //1번으로 고정(수정필요!!)

	            // SQL 실행 후 조회 결과 저장
	            try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (자동으로 닫힘)

	                // 조회 결과가 있는 동안 반복
	                while (rs.next()) { // 결과를 한 줄씩 읽음

	                    // 데이터베이스에서 가져온 정보를 한 행으로 구성
	                    Object[] row = { // 한 줄 값을 배열로
	                        rs.getInt("user_id"), // 조회 결과에서 user_id 칸 값
	                        rs.getString("login_id"), // 조회 결과에서 login_id 칸 값
	                        rs.getString("name"), // 조회 결과에서 name 칸 값
	                        rs.getString("student_no"), // 조회 결과에서 student_no 칸 값
	                        rs.getString("role"), // 조회 결과에서 role 칸 값
	                        rs.getTimestamp("joined_at") // 조회 결과에서 joined_at 칸 값
	                    };

	                    // GUI 표에 한 행 추가
	                    tableModel.addRow(row); // 표에 한 줄 추가
	                }
	            }
	        }
	    }

    // 새로운 팀원을 데이터베이스에 등록하는 메서드
    public static void insertMember( // 팀원 등록 메서드
            Connection conn, // DB 연결
            int teamId, // 팀 번호
            String loginId, // 아이디
            String password, // 비밀번호
            String name, // 이름
            String role) throws SQLException { // 역할 (오류는 화면으로 넘김)

        // users 테이블에 사용자 정보를 저장하는 SQL
        String userSql = """
                INSERT INTO users (login_id, password, name, student_no)
                VALUES (?, ?, ?, ?)
                """; // SQL 끝

        // team_members 테이블에 팀 소속 정보를 저장하는 SQL
        String memberSql = """
                INSERT INTO team_members (team_id, user_id, role)
                VALUES (?, ?, ?)
                """; // SQL 끝

        // 기존 자동 커밋 설정 저장
        boolean originalAutoCommit = conn.getAutoCommit(); // 원래 자동 저장 설정 기억

        try { // 오류가 날 수 있는 코드 시작
            // 두 번의 INSERT를 하나의 작업으로 처리
            // 흐름 [팀원 4] 트랜잭션 시작: users INSERT → team_members INSERT → commit() → 다시 MemberFrame
            conn.setAutoCommit(false); // 자동 저장 끄기 (트랜잭션 시작)

            int userId = 0; // 새 회원 번호 변수

            // 먼저 users 테이블에 사용자 등록
            try (PreparedStatement pstmt = // users INSERT 준비 (자동으로 닫힘)
                    conn.prepareStatement(userSql, // SQL
                            PreparedStatement.RETURN_GENERATED_KEYS)) { // 새로 만든 번호를 돌려받게 설정

                // ? 자리에 사용자 정보 입력
                pstmt.setString(1, loginId); // 1번째 ?에 아이디 넣기
                pstmt.setString(2, password); // 2번째 ?에 비밀번호 넣기
                pstmt.setString(3, name); // 3번째 ?에 이름 넣기
                pstmt.setString(4, loginId); // 4번째 ?에 아이디 넣기

                // 사용자 정보 등록 실행
                pstmt.executeUpdate(); // INSERT/UPDATE/DELETE 실행

                // 자동 생성된 user_id 가져오기
                try (ResultSet rs = pstmt.getGeneratedKeys()) { // 새 번호 받기 (자동으로 닫힘)
                    if (rs.next()) { // 결과가 한 줄 있으면
                        userId = rs.getInt(1); // 새 회원 번호 저장
                    } else {
                        throw new SQLException("회원 번호를 가져오지 못했습니다."); // 번호가 없으면 직접 오류 만들기
                    }
                }
                
            }

            // team_members 테이블에 팀원 정보 등록
            try (PreparedStatement pstmt = conn.prepareStatement(memberSql)) { // team_members INSERT 준비 (자동으로 닫힘)

                // 팀 번호, 사용자 번호, 역할 입력
                pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기
                pstmt.setInt(2, userId); // 2번째 ?에 사용자 번호 넣기
                pstmt.setString(3, role); // 3번째 ?에 역할 넣기

                // 팀원 등록 실행
                pstmt.executeUpdate(); // INSERT/UPDATE/DELETE 실행
            }

            // 두 등록 작업 모두 성공하면 저장
            conn.commit(); // 둘 다 성공 → 진짜 저장

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴

            // 오류가 발생하면 등록 작업 전체 취소
            conn.rollback(); // 하나라도 실패 → 전부 취소

            // 오류를 호출한 곳으로 전달
            throw e; // 오류를 화면으로 다시 넘김

        } finally { // 오류가 나도 반드시 실행되는 부분

            // 기존 자동 커밋 설정으로 복원
            conn.setAutoCommit(originalAutoCommit); // 자동 저장 설정 되돌리기
        }
    }

    // 기존 팀원의 정보를 수정하는 메서드
    public static void updateMember( // 팀원 수정 메서드
            Connection conn, // DB 연결
            int teamId, // 팀 번호
            int userId, // 회원 번호
            String name, // 이름
            String studentNo, // 학번
            String role) throws SQLException { // 역할 (오류는 화면으로 넘김)

        // users 테이블의 이름과 학번을 수정하는 SQL
        String userSql = """
                UPDATE users
                SET name = ?, student_no = ?
                WHERE user_id = ?
                """; // SQL 끝

        // team_members 테이블의 역할을 수정하는 SQL
        String memberSql = """
                UPDATE team_members
                SET role = ?
                WHERE team_id = ? AND user_id = ?
                """; // SQL 끝

        // 기존 자동 커밋 설정 저장
        boolean originalAutoCommit = conn.getAutoCommit(); // 원래 자동 저장 설정 기억

        try { // 오류가 날 수 있는 코드 시작

            // 두 테이블의 수정을 하나의 작업으로 처리
            conn.setAutoCommit(false); // 자동 저장 끄기 (트랜잭션 시작)

            // users 테이블 정보 수정
            try (PreparedStatement pstmt = conn.prepareStatement(userSql)) { // users UPDATE 준비 (자동으로 닫힘)

                // 수정할 이름, 학번, 회원 번호 입력
                pstmt.setString(1, name); // 1번째 ?에 이름 넣기
                pstmt.setString(2, studentNo); // 2번째 ?에 학번 넣기
                pstmt.setInt(3, userId); // 3번째 ?에 사용자 번호 넣기

                // SQL 실행
                pstmt.executeUpdate(); // INSERT/UPDATE/DELETE 실행
            }

            // team_members 테이블 역할 수정
            try (PreparedStatement pstmt = conn.prepareStatement(memberSql)) { // team_members UPDATE 준비 (자동으로 닫힘)

                // 수정할 역할, 팀 번호, 회원 번호 입력
                pstmt.setString(1, role); // 1번째 ?에 역할 넣기
                pstmt.setInt(2, teamId); // 2번째 ?에 팀 번호 넣기
                pstmt.setInt(3, userId); // 3번째 ?에 사용자 번호 넣기

                // SQL 실행
                pstmt.executeUpdate(); // INSERT/UPDATE/DELETE 실행
            }

            // 두 수정 작업 모두 성공하면 저장
            conn.commit(); // 둘 다 성공 → 진짜 저장

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴

            // 오류가 발생하면 수정 작업 취소
            conn.rollback(); // 실패 → 전부 취소

            // 오류를 호출한 곳으로 전달
            throw e; // 오류를 화면으로 다시 넘김

        } finally { // 오류가 나도 반드시 실행되는 부분

            // 기존 자동 커밋 설정으로 복원
            conn.setAutoCommit(originalAutoCommit); // 자동 저장 설정 되돌리기
        }
    }

 // 팀에서 팀원 삭제
 public static void deleteMember(Connection conn, int teamId, int userId) throws SQLException { // 팀 소속 삭제 메서드

     // 팀원 정보를 삭제하는 SQL문
     String sql = """
         DELETE FROM team_members
         WHERE team_id = ? AND user_id = ?
         """; // SQL 끝

     // SQL문 실행 준비
     try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)

         // 첫 번째 물음표에 팀 번호 설정
         pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기

         // 두 번째 물음표에 회원 번호 설정
         pstmt.setInt(2, userId); // 2번째 ?에 사용자 번호 넣기

         // 삭제 SQL 실행
         pstmt.executeUpdate(); // INSERT/UPDATE/DELETE 실행
     }
 }
	}
