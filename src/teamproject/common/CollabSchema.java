package teamproject.common;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import teamproject.material.MaterialDAO;

public class CollabSchema {

    private static final String CREATE_TEAM_MEMO =
            "CREATE TABLE IF NOT EXISTS team_memo ("
            + " team_id    INT PRIMARY KEY,"
            + " content    TEXT,"
            + " version    INT NOT NULL DEFAULT 0,"
            + " updated_by INT NULL,"
            + " updated_at DATETIME NULL,"
            + " FOREIGN KEY (team_id) REFERENCES teams(team_id),"
            + " FOREIGN KEY (updated_by) REFERENCES users(user_id)"
            + ")";

    private static final String CREATE_BOARD_POSTS =
            "CREATE TABLE IF NOT EXISTS board_posts ("
            + " post_id    INT AUTO_INCREMENT PRIMARY KEY,"
            + " team_id    INT NOT NULL,"
            + " user_id    INT NOT NULL,"
            + " content    VARCHAR(500) NOT NULL,"
            + " color      VARCHAR(20) NOT NULL DEFAULT '노랑',"
            + " likes      INT NOT NULL DEFAULT 0,"
            + " created_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
            + " FOREIGN KEY (team_id) REFERENCES teams(team_id),"
            + " FOREIGN KEY (user_id) REFERENCES users(user_id)"
            + ")";

    private static final String CREATE_PAGES =
            "CREATE TABLE IF NOT EXISTS pages ("
            + " page_id    INT AUTO_INCREMENT PRIMARY KEY,"
            + " team_id    INT NOT NULL,"
            + " title      VARCHAR(100) NOT NULL,"
            + " content    TEXT,"
            + " updated_by INT NULL,"
            + " updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
            + " FOREIGN KEY (team_id) REFERENCES teams(team_id),"
            + " FOREIGN KEY (updated_by) REFERENCES users(user_id)"
            + ")";

    public static void prepare(Connection conn) throws SQLException {
        String[] sqlList = {CREATE_TEAM_MEMO, CREATE_BOARD_POSTS, CREATE_PAGES};

        Statement stmt = null;
        try {
            stmt = conn.createStatement();
            // 흐름 [시작 13] 표 3개를 CREATE TABLE IF NOT EXISTS로 만듦 → 다시 MainFrame
            for (String sql : sqlList) {
                stmt.executeUpdate(sql);
            }
        } finally {
            if (stmt != null) {
                stmt.close();
            }
        }

        fixMaterials(conn);
    }

    private static void fixMaterials(Connection conn) {

        MaterialDAO.createTableIfNotExist(conn);

        Statement stmt = null;
        try {
            stmt = conn.createStatement();

            try {
                stmt.executeUpdate("ALTER TABLE materials MODIFY uploader_id INT NULL");
            } catch (SQLException e) {
            }

            try {
                stmt.executeUpdate("UPDATE materials SET url = link_url"
                        + " WHERE (url IS NULL OR url = '') AND link_url IS NOT NULL");
            } catch (SQLException e) {
            }

        } catch (SQLException e) {
        } finally {
            if (stmt != null) {
                try {
                    stmt.close();
                } catch (SQLException e) {
                }
            }
        }
    }
}
