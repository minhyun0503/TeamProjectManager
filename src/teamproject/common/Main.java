package teamproject.common; // 이 파일이 속한 패키지

import java.sql.Connection; //DB연결을 나타내는 인터페이스
import java.sql.DriverManager; // DriverManager: DB 연결을 만들어 주는 클래스
import java.sql.SQLException; // SQLException: DB 관련 오류
import javax.swing.JOptionPane; // JOptionPane: 팝업 창

import java.util.Arrays; //자바 배열관련
import java.util.TimeZone; // TimeZone: 시간대
import javax.swing.JPasswordField;//입력한 문자를 화면에서 가려주는 비밀번호 입력 컴포넌트
import teamproject.login.LoginFrame; // 로그인·팀원 관리 담당 LoginFrame 클래스를 쓰려고 가져옴

// [코드 흐름 따라가기]
// 실행 순서를 따라가는 주석은 모두 "흐름 [이름 번호]"로 시작한다. (예: 흐름 [시작 1], 흐름 [업무 5])
//  - Eclipse 메뉴 Window > Show View > Tasks(작업) 창을 열면 흐름 주석이 전부 모여 있고, 더블클릭하면 그 줄로 이동한다.
//    (안 보이면 Project > Clean 한 번. 또는 Ctrl+H > File Search에서 "흐름 [업무" 처럼 검색)
//  - 주석에 "→ 클래스.메서드()"가 있으면 그 메서드 이름을 Ctrl+클릭해서 다음 단계로 넘어간다.
//  - 이름: 시작(프로그램 시작~통합 화면), 업무, 칸반, 일정, 메모, 보드, 문서, 팀원, 자료, 대시보드
public class Main { // 프로그램 시작 클래스

    // MySQL 접속 정보
    public static void main(String[] args) { // 프로그램이 처음 실행하는 main 메서드

        // [시간대] PC의 시간대 설정과 상관없이 프로그램 전체를 한국시간으로 맞춘다.
        // 화면에 보이는 시각, 오늘 날짜(LocalDate.now()) 계산이 모두 한국시간 기준이 된다.
        // DB 연결보다 먼저 실행해야 한다.
        // 흐름 [시작 1] 프로그램은 이 main()에서 시작한다. 먼저 시간대를 한국시간으로 맞춤
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul")); // 기본 시간대를 한국시간으로 설정
    	
    	// 흐름 [시작 2] MySQL 비밀번호를 팝업으로 입력받음
    	JPasswordField passwordField = new JPasswordField(); //비밀번호 입력칸 객체 생성
    	 
    	 // JOptionPane(스윙): 간단한 팝업 창을 띄우는 클래스. 확인/취소 중 누른 버튼 번호를 돌려준다
    	 int result = JOptionPane.showConfirmDialog( // 확인/취소 팝업을 띄우고 누른 버튼 번호를 받음
                 null, // 부모 창 없음(화면 가운데)
                 passwordField, // 팝업 안에 넣을 비밀번호 입력칸
                 "MySQL 비밀번호 입력", // 팝업 제목
                 JOptionPane.OK_CANCEL_OPTION, // 확인/취소 버튼
                 JOptionPane.PLAIN_MESSAGE //팝업 창 구성요소 5가지
         );
    	 
    	 // 사용자가 취소한 경우 프로그램 종료
         if (result != JOptionPane.OK_OPTION) { // 확인이 아니면(취소·X)
             return; // main을 끝내서 프로그램 종료
         }
    	 
    	  char[] passwordChars = passwordField.getPassword(); // 입력한 비밀번호를 char 배열로 꺼냄
          String password = new String(passwordChars); //문자열로 변환
          Arrays.fill(passwordChars, '\0'); //보안을 위해 사용이끝난 passwordChars 문자배열을 \0으로 덮어씀.
    	 


          try { // 오류가 날 수 있는 코드 시작
              // try-with-resources 대신 일반 try 사용: 연결을 닫지 않고 LoginFrame에 넘겨줌
              // 흐름 [시작 3] DB 연결 → DB_connection.getConnection()으로 이동
              Connection conn = DB_connection.getConnection(password); // DB_connection 클래스의 정적메서드 호출

              System.out.println("MySQL 연결 성공!"); // 콘솔에 연결 성공 출력

              // 흐름 [시작 5] 로그인 창 생성 → LoginFrame 생성자로 이동
              new LoginFrame(conn).setVisible(true); // 로그인 창 띄우기 (이후 화면은 스윙이 버튼 이벤트로 이어서 실행)
              
           // 업무 관리 화면 생성
              /*TaskFrame frame = new TaskFrame(conn);

              // 업무 관리 창 띄우기
              frame.setVisible(true);*/

          } catch (SQLException e) { // 연결 실패 시
              JOptionPane.showMessageDialog(null, // 오류 팝업 띄우기
                      "MySQL 연결 실패: " + e.getMessage(), // 오류 내용 글자
                      "오류", JOptionPane.ERROR_MESSAGE); // 제목과 오류 아이콘
          }
      }
  }