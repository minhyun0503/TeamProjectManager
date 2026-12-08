package teamproject.common;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.swing.JOptionPane;

import java.util.Arrays;
import java.util.TimeZone;
import javax.swing.JPasswordField;
import teamproject.login.LoginFrame;

// 실행 순서를 따라가는 주석은 모두 "흐름 [이름 번호]"로 시작한다. (예: 흐름 [시작 1], 흐름 [업무 5])
//    (안 보이면 Project > Clean 한 번. 또는 Ctrl+H > File Search에서 "흐름 [업무" 처럼 검색)
public class Main {

    public static void main(String[] args) {

        // 흐름 [시작 1] 프로그램은 이 main()에서 시작한다. 먼저 시간대를 한국시간으로 맞춤
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"));
    	
    	// 흐름 [시작 2] MySQL 비밀번호를 팝업으로 입력받음
    	JPasswordField passwordField = new JPasswordField();
    	 
    	 int result = JOptionPane.showConfirmDialog(
                 null,
                 passwordField,
                 "MySQL 비밀번호 입력",
                 JOptionPane.OK_CANCEL_OPTION,
                 JOptionPane.PLAIN_MESSAGE
         );
    	 
         if (result != JOptionPane.OK_OPTION) {
             return;
         }
    	 
    	  char[] passwordChars = passwordField.getPassword();
          String password = new String(passwordChars);
          Arrays.fill(passwordChars, '\0');
    	 
          try {
              // 흐름 [시작 3] DB 연결 → DB_connection.getConnection()으로 이동
              Connection conn = DB_connection.getConnection(password);

              System.out.println("MySQL 연결 성공!");

              // 흐름 [시작 5] 로그인 창 생성 → LoginFrame 생성자로 이동
              new LoginFrame(conn).setVisible(true);
              
          } catch (SQLException e) {
              JOptionPane.showMessageDialog(null,
                      "MySQL 연결 실패: " + e.getMessage(),
                      "오류", JOptionPane.ERROR_MESSAGE);
          }
      }
  }