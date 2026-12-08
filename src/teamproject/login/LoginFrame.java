package teamproject.login;//이 파일이 속한 패키지

import java.awt.GridLayout;//java.desktop 모듈 - 격자(행·열) 배치
import java.sql.Connection;//java.sql 모듈 - DB 연결
import java.sql.SQLException;//java.sql 모듈 - DB 오류
import java.util.Arrays;//java.base 모듈 - 비밀번호 배열을 지움
import java.util.prefs.Preferences;//java.prefs 모듈 - 아이디를 컴퓨터에 저장

import javax.swing.BorderFactory;//java.desktop 모듈 - 여백 만들기
import javax.swing.JButton;//java.desktop 모듈 - 버튼
import javax.swing.JCheckBox;//java.desktop 모듈 - 체크 상자
import javax.swing.JFrame;//java.desktop 모듈 - 창
import javax.swing.JLabel;//java.desktop 모듈 - 글자 표시
import javax.swing.JOptionPane;//java.desktop 모듈 - 팝업 창
import javax.swing.JPanel;//java.desktop 모듈 - 부품을 담는 판
import javax.swing.JPasswordField;//java.desktop 모듈 - 비밀번호 입력칸(글자 가림)
import javax.swing.JTextField;//java.desktop 모듈 - 한 줄 입력칸
import javax.swing.SwingUtilities;//java.desktop 모듈 - 화면 작업 예약(invokeLater)
import teamproject.common.LoginUser;//팀 코드(DB·공통 담당) - 로그인한 사람 정보
import teamproject.common.MainFrame;//팀 코드(DB·공통 담당) - 로그인 후 통합 화면
import teamproject.common.TeamCreateDialog;//팀 코드(DB·공통 담당) - 새 팀 만들기 창

public class LoginFrame extends JFrame {//로그인 창 (JFrame을 상속)

    private final Connection conn;//Main에서 전달받은 DB 연결
    private JTextField idField;//아이디(학번) 입력칸
    private JPasswordField pwField;//비밀번호 입력칸

    //Preferences는 프로그램을 껐다 켜도 남는 작은 설정 저장소 (비밀번호는 저장하지 않음)
    private static final Preferences PREFS = Preferences.userNodeForPackage(LoginFrame.class);//아이디 저장소
    private static final String KEY_SAVED_ID = "savedLoginId";//저장할 때 쓰는 이름표
    private JCheckBox saveIdBox;//"아이디 저장" 체크 상자

    public LoginFrame(Connection conn) {//로그인 창 생성자 (화면 조립 + 버튼 연결)
        this.conn = conn;//전달받은 연결을 이 클래스의 필드에 저장

        //창 설정
        setTitle("로그인");//창 제목
        setSize(320, 220);//창 크기 (가로 320, 세로 220)
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);//X 버튼을 누르면 프로그램 종료
        setLocationRelativeTo(null);//창을 화면 가운데에 배치

        //부품을 올릴 판 만들기
        JPanel panel = new JPanel(new GridLayout(4, 2, 5, 5));//4줄 2칸 격자 판 (칸 사이 간격 5)
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));//판 둘레 여백 15 (위, 왼쪽, 아래, 오른쪽)

        idField = new JTextField();//아이디 입력칸 생성
        pwField = new JPasswordField();//비밀번호 입력칸 생성
        JButton loginButton = new JButton("로그인");//로그인 버튼 생성

        //판에 넣은 순서대로 2개씩 한 줄을 채움
        panel.add(new JLabel("아이디(학번)"));//1줄 왼쪽: 글자
        panel.add(idField);//1줄 오른쪽: 아이디 칸
        panel.add(new JLabel("비밀번호"));//2줄 왼쪽: 글자
        panel.add(pwField);//2줄 오른쪽: 비밀번호 칸
        panel.add(new JLabel(""));//3줄 왼쪽: 빈 칸 (체크 상자를 오른쪽에 두려고)
        saveIdBox = new JCheckBox("아이디 저장");//아이디 저장 체크 상자 생성
        panel.add(saveIdBox);//3줄 오른쪽: 아이디 저장 체크 상자
        JButton newTeamButton = new JButton("새 팀 만들기");//새 팀 만들기 버튼 생성 (DB·공통 담당)
        panel.add(newTeamButton);//4줄 왼쪽: 새 팀 만들기 버튼
        panel.add(loginButton);//4줄 오른쪽: 로그인 버튼

        add(panel);//완성된 판을 창에 붙임

        //지난번에 저장한 아이디가 있으면 미리 채워 둠
        String savedId = PREFS.get(KEY_SAVED_ID, "");//저장된 아이디 읽기 (없으면 "")
        if (!savedId.isEmpty()) {//저장된 아이디가 있으면
            idField.setText(savedId);//아이디 칸에 채우기
            saveIdBox.setSelected(true);//체크 상자도 체크된 상태로
            SwingUtilities.invokeLater(() -> pwField.requestFocusInWindow());//비밀번호 칸에 커서 (예약)
        }

        //버튼에 할 일 연결 (e -> ... 는 람다식: 이벤트가 오면 오른쪽을 실행)
        loginButton.addActionListener(e -> doLogin());//로그인 버튼 클릭 → doLogin()
        pwField.addActionListener(e -> doLogin());//비밀번호 칸에서 Enter → doLogin()

        newTeamButton.addActionListener(e -> {//새 팀 만들기 버튼 클릭 (DB·공통 담당)
            String createdId = TeamCreateDialog.show(this, conn);//입력창 띄우기 (취소하면 null)
            if (createdId != null) {//팀을 만들었으면
                idField.setText(createdId);//아이디 칸에 채우기
                pwField.setText("");//비밀번호 칸 비우기
                pwField.requestFocusInWindow();//바로 비밀번호를 칠 수 있게 커서 이동
            }
        });
    }

    private void doLogin() {//로그인 처리: 입력값 확인 → DB 확인 → 성공/실패
        //입력값 꺼내기
        String loginId = idField.getText().trim();//아이디 (앞뒤 공백 제거)

        char[] pwChars = pwField.getPassword();//비밀번호를 char 배열로 꺼냄
        String loginPw = new String(pwChars);//문자열로 변환
        Arrays.fill(pwChars, '\0');//보안을 위해 배열을 지움 (메모리에 비밀번호가 남지 않게)

        //빈칸 검사
        if (loginId.isEmpty() || loginPw.isEmpty()) {//둘 중 하나라도 비었으면
            JOptionPane.showMessageDialog(this, "아이디와 비밀번호를 입력하세요.");//안내 팝업
            return;//DB에 가지 않고 끝냄
        }

        try {//DB 오류가 날 수 있는 코드 시작
            String name = UserDAO.login(conn, loginId, loginPw);//DB로 확인: 맞으면 이름, 틀리면 null

            if (name != null) {//이름이 있으면 로그인 성공
                int userId = UserDAO.findUserId(conn, loginId);//사용자 번호 찾기 (DB·공통 담당)
                LoginUser.login(userId, name);//로그인한 사람 기억 (DB·공통 담당)

                saveLoginId(loginId);//아이디 저장 또는 삭제 (성공했을 때만)

                JOptionPane.showMessageDialog(this, name + "님 환영합니다!");//환영 팝업
                new MainFrame(conn).setVisible(true);//통합 화면 열기
                dispose();//로그인 창 닫기
            } else {//null이면 로그인 실패
                JOptionPane.showMessageDialog(this,//실패 팝업
                        "아이디 또는 비밀번호가 틀렸습니다.",//실패 안내 글자
                        "로그인 실패", JOptionPane.ERROR_MESSAGE);//제목과 오류 아이콘
                pwField.setText("");//비밀번호 칸만 비움 (아이디는 그대로)
            }
        } catch (SQLException e) {//DB 오류가 나면 여기로 옴 (프로그램이 꺼지지 않게)
            JOptionPane.showMessageDialog(this,//DB 오류 팝업
                    "DB 오류: " + e.getMessage(),//오류 내용
                    "오류", JOptionPane.ERROR_MESSAGE);//제목과 오류 아이콘
        }
    }

    private void saveLoginId(String loginId) {//체크했으면 아이디 저장, 체크를 풀었으면 삭제
        try {//저장 중 오류가 날 수 있는 코드 시작
            if (saveIdBox.isSelected()) {//체크돼 있으면
                PREFS.put(KEY_SAVED_ID, loginId);//아이디 저장 (이름표, 값)
            } else {//체크가 풀려 있으면
                PREFS.remove(KEY_SAVED_ID);//저장된 아이디 지우기
            }
        } catch (Exception e) {//저장이 실패해도 로그인은 계속되게 함
            System.out.println("아이디 저장 실패: " + e.getMessage());//콘솔에만 알림
        }
    }
}
