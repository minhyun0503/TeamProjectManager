package teamproject.common;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DB_connection {

    private static final String URL =
            "jdbc:mysql://mysql-3b00e226-minhyun030503-11b1.b.aivencloud.com:22196/team_project?sslMode=REQUIRED"
            + "&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true";

    private static final String USER = "avnadmin";

    public static Connection getConnection(String password)
            throws SQLException {

        // 흐름 [시작 4] 드라이버가 MySQL에 접속해 Connection을 돌려줌 → 다시 Main으로
        return DriverManager.getConnection(URL, USER, password);
    }
}
