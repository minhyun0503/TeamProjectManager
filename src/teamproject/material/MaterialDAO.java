package teamproject.material; // 이 파일이 속한 패키지

import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.PreparedStatement; // PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet; // ResultSet: SELECT 조회 결과
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.util.ArrayList; // ArrayList: 크기가 늘어나는 목록
import java.util.List; // List: 목록 인터페이스
import javax.swing.table.DefaultTableModel; // DefaultTableModel: 표 데이터

// 이 파일에서 자주 나오는 문법
//  - """ ... """ : 텍스트 블록(Java 15부터). 여러 줄 문자열을 + 없이 그대로 쓰는 방법 (긴 SQL을 보기 좋게 쓰려고 사용)
//  - try (자원 선언) { } : try-with-resources. 괄호 안에서 만든 PreparedStatement · ResultSet을 블록이 끝나면 자동으로 close()
//    (try { } finally { 객체.close(); } 로 직접 닫는 것과 같은 뜻)
public class MaterialDAO { // 자료 DAO

    // 자료 한 개의 정보를 담는 작은 클래스 (밖에서는 MaterialDAO.MaterialInfo 라고 부른다)
    public static class MaterialInfo { // 자료 하나를 담는 클래스 (MaterialDAO.MaterialInfo)
        private final int materialId; // 자료 번호
        private final String title; // 자료명
        private final String description; // 설명
        private final String url; // URL
        private final String createdAt; // 등록일

        public MaterialInfo(int materialId, String title, String description, String url, String createdAt) { // 생성자: 값 5개를 받아 저장
            this.materialId = materialId; // 받은 자료 번호를 필드에 저장
            this.title = title; // 받은 제목를 필드에 저장
            this.description = description; // 받은 설명를 필드에 저장
            this.url = url; // 받은 URL를 필드에 저장
            this.createdAt = createdAt; // 받은 작성 시각를 필드에 저장
        }

        public int getMaterialId() { return materialId; } // 자료 번호 값을 돌려주는 getter
        public String getTitle() { return title; } // 제목 값을 돌려주는 getter
        public String getDescription() { return description; } // 설명 값을 돌려주는 getter
        public String getUrl() { return url; } // URL 값을 돌려주는 getter
        public String getCreatedAt() { return createdAt; } // 작성 시각 값을 돌려주는 getter
    }

    // 클라우드 DB(Aiven)에 materials 테이블 및 url 컬럼 자동 보완
    public static void createTableIfNotExist(Connection conn) { // materials 표와 url 칸을 준비하는 메서드
        String sqlCreate = """
                CREATE TABLE IF NOT EXISTS materials (
                    material_id INT AUTO_INCREMENT PRIMARY KEY,
                    team_id INT NOT NULL,
                    title VARCHAR(100) NOT NULL,
                    description TEXT,
                    url VARCHAR(500) NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """; // SQL 끝
        try (PreparedStatement pstmt = conn.prepareStatement(sqlCreate)) { // SQL 준비 (자동으로 닫힘)
            pstmt.executeUpdate(); // INSERT/UPDATE/DELETE 실행
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            // 테이블 생성 관련 예외 무시
        }

        // 기존 materials 테이블에 url 컬럼이 없을 경우를 대비해 자동으로 추가
        String sqlAlter = "ALTER TABLE materials ADD COLUMN url VARCHAR(500) NOT NULL"; // url 칸 추가 SQL
        try (PreparedStatement pstmt = conn.prepareStatement(sqlAlter)) { // SQL 준비 (자동으로 닫힘)
            pstmt.executeUpdate(); // INSERT/UPDATE/DELETE 실행
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            // 이미 url 컬럼이 존재하는 경우 발생하는 정상 오류는 무시
        }
    }

    public static void loadMaterials(Connection conn, DefaultTableModel tableModel, int teamId) throws SQLException { // 자료 목록을 표에 채우는 메서드
        createTableIfNotExist(conn); // 표 먼저 준비

        String sql = """
                SELECT material_id, title, description, url, created_at
                FROM materials
                WHERE team_id = ?
                ORDER BY material_id DESC
                """; // SQL 끝

        tableModel.setRowCount(0); // 표의 기존 줄을 모두 지움

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기
            try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (자동으로 닫힘)
                while (rs.next()) { // 결과를 한 줄씩 읽음
                    Object[] row = { // 한 줄 값을 배열로
                        rs.getInt("material_id"), // 조회 결과에서 material_id 칸 값
                        rs.getString("title"), // 조회 결과에서 title 칸 값
                        rs.getString("description"), // 조회 결과에서 description 칸 값
                        rs.getString("url"), // 조회 결과에서 url 칸 값
                        rs.getTimestamp("created_at") // 조회 결과에서 created_at 칸 값
                    };
                    tableModel.addRow(row); // 표에 한 줄 추가
                }
            }
        }
    }

    public static List<MaterialInfo> getRecentMaterials(Connection conn, int teamId, int limit) throws SQLException { // 최근 자료를 limit개 읽는 메서드
        createTableIfNotExist(conn); // 표 먼저 준비

        String sql = """
                SELECT material_id, title, description, url, created_at
                FROM materials
                WHERE team_id = ?
                ORDER BY material_id DESC
                LIMIT ?
                """; // SQL 끝

        List<MaterialInfo> list = new ArrayList<>(); // 자료를 담을 빈 목록
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기
            pstmt.setInt(2, limit); // 2번째 ?에 limit 넣기
            try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (자동으로 닫힘)
                while (rs.next()) { // 결과를 한 줄씩 읽음
                    list.add(new MaterialInfo( // 한 줄로 MaterialInfo를 만들어 추가
                        rs.getInt("material_id"), // 조회 결과에서 material_id 칸 값
                        rs.getString("title"), // 조회 결과에서 title 칸 값
                        rs.getString("description"), // 조회 결과에서 description 칸 값
                        rs.getString("url"), // 조회 결과에서 url 칸 값
                        rs.getTimestamp("created_at").toString() // 조회 결과에서 created_at 칸 값 (글자로 변환)
                    ));
                }
            }
        }
        return list; // 목록 반환
    }

    public static void insertMaterial(Connection conn, int teamId, String title, String description, String url) throws SQLException { // 자료 등록 메서드
        createTableIfNotExist(conn); // 표 먼저 준비

        String sql = """
                INSERT INTO materials (team_id, title, description, url)
                VALUES (?, ?, ?, ?)
                """; // SQL 끝

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기
            pstmt.setString(2, title); // 2번째 ?에 제목 넣기
            pstmt.setString(3, description); // 3번째 ?에 설명 넣기
            pstmt.setString(4, url); // 4번째 ?에 URL 넣기
            pstmt.executeUpdate(); // INSERT/UPDATE/DELETE 실행
        }
    }

    public static MaterialInfo findMaterial(Connection conn, int materialId) throws SQLException { // 자료 하나를 읽는 메서드
        String sql = "SELECT title, description, url, created_at FROM materials WHERE material_id = ?"; // 자료 하나 조회 SQL
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, materialId); // 1번째 ?에 자료 번호 넣기
            try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (자동으로 닫힘)
                if (rs.next()) { // 결과가 한 줄 있으면
                    return new MaterialInfo( // MaterialInfo를 만들어 반환
                        materialId, // 자료 번호
                        rs.getString("title"), // 조회 결과에서 title 칸 값
                        rs.getString("description"), // 조회 결과에서 description 칸 값
                        rs.getString("url"), // 조회 결과에서 url 칸 값
                        rs.getTimestamp("created_at").toString() // 조회 결과에서 created_at 칸 값 (글자로 변환)
                    );
                }
            }
        }
        return null; // 없으면 null 반환
    }

    public static boolean updateMaterial(Connection conn, int materialId, String title, String description, String url) throws SQLException { // 자료 수정 메서드 (바뀌면 true)
        String sql = """
                UPDATE materials
                SET title = ?, description = ?, url = ?
                WHERE material_id = ?
                """; // SQL 끝

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setString(1, title); // 1번째 ?에 제목 넣기
            pstmt.setString(2, description); // 2번째 ?에 설명 넣기
            pstmt.setString(3, url); // 3번째 ?에 URL 넣기
            pstmt.setInt(4, materialId); // 4번째 ?에 자료 번호 넣기
            return pstmt.executeUpdate() > 0; // 바뀐 줄이 있으면 true
        }
    }

    public static boolean deleteMaterial(Connection conn, int materialId) throws SQLException { // 자료 삭제 메서드
        String sql = "DELETE FROM materials WHERE material_id = ?"; // 자료 DELETE SQL
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) { // SQL 준비 (자동으로 닫힘)
            pstmt.setInt(1, materialId); // 1번째 ?에 자료 번호 넣기
            return pstmt.executeUpdate() > 0; // 바뀐 줄이 있으면 true
        }
    }
}