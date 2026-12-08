	package teamproject.member;//이 파일이 속한 패키지

	import java.sql.Connection;//java.sql 모듈 - DB 연결
	import java.sql.PreparedStatement;//java.sql 모듈 - ?를 채워 SQL을 실행 (SQL 인젝션 방지)
	import java.sql.ResultSet;//java.sql 모듈 - SELECT 결과
	import java.sql.SQLException;//java.sql 모듈 - DB 오류

	import javax.swing.table.DefaultTableModel;//java.desktop 모듈 - 표 데이터

	public class MemberDAO {//팀원(users + team_members 표) SQL만 담당하는 클래스 (DAO, 메서드는 전부 static)

	    //팀원 목록 불러오기: users와 team_members를 JOIN해서 이 팀 사람만 표에 채움
	    public static void loadMembers(//팀원 목록을 표에 채우는 메서드
	            Connection conn,//DB 연결
	            DefaultTableModel tableModel,//표 데이터
	            int teamId) throws SQLException {//팀 번호 (오류는 화면으로 넘김)

	        //텍스트 블록(따옴표 3개): 긴 SQL을 + 없이 여러 줄로 쓰는 문법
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
	                """;

	        tableModel.setRowCount(0);//표의 기존 줄을 모두 지움

	        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (자동으로 닫힘)

	            pstmt.setInt(1, teamId);//?에 지금 보고 있는 팀 번호 넣기

	            try (ResultSet rs = pstmt.executeQuery()) {//SELECT 실행 (자동으로 닫힘)

	                while (rs.next()) {//결과가 있는 동안 한 줄씩 반복 (여러 줄이라 if가 아니라 while)

	                    Object[] row = {//한 줄 값을 배열로
	                        rs.getInt("user_id"),//조회 결과에서 user_id 칸 값
	                        rs.getString("login_id"),//조회 결과에서 login_id 칸 값
	                        rs.getString("name"),//조회 결과에서 name 칸 값
	                        rs.getString("student_no"),//조회 결과에서 student_no 칸 값
	                        rs.getString("role"),//조회 결과에서 role 칸 값
	                        rs.getTimestamp("joined_at")//조회 결과에서 joined_at 칸 값
	                    };

	                    tableModel.addRow(row);//표에 한 줄 추가
	                }
	            }
	        }
	    }

    //팀원 등록: ① users에 계정 만들기 → ② 새로 생긴 번호로 team_members에 팀 소속 추가
    //두 INSERT를 트랜잭션으로 묶어서 하나라도 실패하면 전부 취소 (팀에 안 속한 계정이 남지 않게)
    public static void insertMember(//팀원 등록 메서드
            Connection conn,//DB 연결
            int teamId,//팀 번호
            String loginId,//아이디
            String password,//비밀번호
            String name,//이름
            String role) throws SQLException {//역할 (오류는 화면으로 넘김)

        //① 계정 만드는 SQL
        String userSql = """
                INSERT INTO users (login_id, password, name, student_no)
                VALUES (?, ?, ?, ?)
                """;

        //② 팀 소속 추가하는 SQL
        String memberSql = """
                INSERT INTO team_members (team_id, user_id, role)
                VALUES (?, ?, ?)
                """;

        boolean originalAutoCommit = conn.getAutoCommit();//원래 자동 저장 설정 기억

        try {//오류가 날 수 있는 코드 시작
            conn.setAutoCommit(false);//자동 저장 끄기 (트랜잭션 시작)

            int userId = 0;//새 회원 번호 변수

            try (PreparedStatement pstmt =//users INSERT 준비 (자동으로 닫힘)
                    conn.prepareStatement(userSql,//SQL
                            PreparedStatement.RETURN_GENERATED_KEYS)) {//새로 만든 번호를 돌려받게 설정

                pstmt.setString(1, loginId);//1번째 ?에 아이디 넣기
                pstmt.setString(2, password);//2번째 ?에 비밀번호 넣기
                pstmt.setString(3, name);//3번째 ?에 이름 넣기
                pstmt.setString(4, loginId);//4번째 ?에 아이디 넣기 (아이디 = 학번이라 학번 칸에도 같이 저장)

                pstmt.executeUpdate();//users INSERT 실행

                try (ResultSet rs = pstmt.getGeneratedKeys()) {//DB가 자동으로 만든 새 회원 번호 받기
                    if (rs.next()) {//결과가 한 줄 있으면
                        userId = rs.getInt(1);//새 회원 번호 저장
                    } else {//위 조건이 아니면
                        throw new SQLException("회원 번호를 가져오지 못했습니다.");//번호가 없으면 직접 오류 만들기
                    }
                }
                
            }

            try (PreparedStatement pstmt = conn.prepareStatement(memberSql)) {//team_members INSERT 준비 (위에서 받은 새 번호 사용)

                pstmt.setInt(1, teamId);//1번째 ?에 팀 번호 넣기
                pstmt.setInt(2, userId);//2번째 ?에 사용자 번호 넣기
                pstmt.setString(3, role);//3번째 ?에 역할 넣기

                pstmt.executeUpdate();//team_members INSERT 실행
            }

            conn.commit();//둘 다 성공 → 진짜 저장

        } catch (SQLException e) {//DB 오류가 나면 여기로 옴

            conn.rollback();//하나라도 실패 → 전부 취소

            throw e;//오류를 화면으로 다시 넘김

        } finally {//오류가 나도 반드시 실행되는 부분

            conn.setAutoCommit(originalAutoCommit);//자동 저장 설정 되돌리기
        }
    }

    //팀원 수정: users의 이름·학번 + team_members의 역할 (등록과 같은 트랜잭션 구조)
    public static void updateMember(//팀원 수정 메서드
            Connection conn,//DB 연결
            int teamId,//팀 번호
            int userId,//회원 번호
            String name,//이름
            String studentNo,//학번
            String role) throws SQLException {//역할 (오류는 화면으로 넘김)

        String userSql = """
                UPDATE users
                SET name = ?, student_no = ?
                WHERE user_id = ?
                """;

        String memberSql = """
                UPDATE team_members
                SET role = ?
                WHERE team_id = ? AND user_id = ?
                """;

        boolean originalAutoCommit = conn.getAutoCommit();//원래 자동 저장 설정 기억

        try {//오류가 날 수 있는 코드 시작

            conn.setAutoCommit(false);//자동 저장 끄기 (트랜잭션 시작)

            try (PreparedStatement pstmt = conn.prepareStatement(userSql)) {//users UPDATE 준비 (자동으로 닫힘)

                pstmt.setString(1, name);//1번째 ?에 이름 넣기
                pstmt.setString(2, studentNo);//2번째 ?에 학번 넣기
                pstmt.setInt(3, userId);//3번째 ?에 사용자 번호 넣기

                pstmt.executeUpdate();//users UPDATE 실행
            }

            try (PreparedStatement pstmt = conn.prepareStatement(memberSql)) {//team_members UPDATE 준비 (자동으로 닫힘)

                pstmt.setString(1, role);//1번째 ?에 역할 넣기
                pstmt.setInt(2, teamId);//2번째 ?에 팀 번호 넣기
                pstmt.setInt(3, userId);//3번째 ?에 사용자 번호 넣기

                pstmt.executeUpdate();//team_members UPDATE 실행
            }

            conn.commit();//둘 다 성공 → 진짜 저장

        } catch (SQLException e) {//DB 오류가 나면 여기로 옴

            conn.rollback();//실패 → 전부 취소

            throw e;//오류를 화면으로 다시 넘김

        } finally {//오류가 나도 반드시 실행되는 부분

            conn.setAutoCommit(originalAutoCommit);//자동 저장 설정 되돌리기
        }
    }

 //팀원 삭제: team_members에서 팀 소속만 지움 (계정과 쓴 글은 남음, SQL이 하나라 트랜잭션 없음)
 public static void deleteMember(Connection conn, int teamId, int userId) throws SQLException {//팀 소속 삭제 메서드

     String sql = """
         DELETE FROM team_members
         WHERE team_id = ? AND user_id = ?
         """;

     try (PreparedStatement pstmt = conn.prepareStatement(sql)) {//SQL 준비 (자동으로 닫힘)

         pstmt.setInt(1, teamId);//1번째 ?에 팀 번호 넣기

         pstmt.setInt(2, userId);//2번째 ?에 사용자 번호 넣기

         pstmt.executeUpdate();//DELETE 실행
     }
 }
	}
