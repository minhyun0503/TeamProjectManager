package teamproject.login; // 이 파일이 속한 패키지

import java.awt.GridLayout; // GridLayout: 격자(행·열) 배치
import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.util.Arrays; // Arrays: 배열 도구
import java.util.prefs.Preferences; // Preferences: 작은 설정값을 이 컴퓨터에 저장 (아이디 저장용)

import javax.swing.BorderFactory; // BorderFactory: 테두리·여백 만들기
import javax.swing.JButton; // JButton: 버튼
import javax.swing.JCheckBox; // JCheckBox: 체크 상자
import javax.swing.JFrame; // JFrame: 창
import javax.swing.JLabel; // JLabel: 글자 표시
import javax.swing.JOptionPane; // JOptionPane: 팝업 창
import javax.swing.JPanel; // JPanel: 부품을 담는 판
import javax.swing.JPasswordField; // JPasswordField: 비밀번호 입력칸(글자 가림)
import javax.swing.JTextField; // JTextField: 한 줄 입력칸
import javax.swing.SwingUtilities; // SwingUtilities: 화면 작업 예약(invokeLater) 도구
import teamproject.common.LoginUser; // DB·공통 담당 LoginUser 클래스를 쓰려고 가져옴
import teamproject.common.MainFrame; // DB·공통 담당 MainFrame 클래스를 쓰려고 가져옴
import teamproject.common.TeamCreateDialog; // DB·공통 담당 TeamCreateDialog 클래스를 쓰려고 가져옴

public class LoginFrame extends JFrame { // 로그인 창 (JFrame을 상속)

    private final Connection conn;    // Main에서 전달받은 DB 연결
    private JTextField idField;       // 아이디(학번) 입력칸
    private JPasswordField pwField;   // 비밀번호 입력칸 (입력 글자가 가려짐)

    // ===== 아이디 저장 (로그인·팀원 담당) =====
    // Preferences: 프로그램을 껐다 켜도 남는 작은 설정 저장소 (Windows는 레지스트리, Mac은 설정 파일에 저장)
    // userNodeForPackage(LoginFrame.class): 이 컴퓨터 사용자의 "teamproject/login" 칸을 쓴다는 뜻
    // ※ 비밀번호는 절대 저장하지 않고 아이디(학번)만 저장한다.
    private static final Preferences PREFS = Preferences.userNodeForPackage(LoginFrame.class); // 설정 저장소
    private static final String KEY_SAVED_ID = "savedLoginId"; // 저장할 때 쓰는 이름표(키)
    private JCheckBox saveIdBox;      // "아이디 저장" 체크 상자

    // 흐름 [시작 6] 로그인 창을 만들고 버튼·Enter에 doLogin()을 연결
    public LoginFrame(Connection conn) { // 로그인 창 생성자
        this.conn = conn; // 전달받은 연결을 이 클래스의 필드에 저장

        setTitle("로그인"); // 창 제목
        setSize(320, 220); // 창 크기 (아이디 저장 줄이 생겨서 높이를 늘림)
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // X 버튼을 누르면 프로그램 종료
        setLocationRelativeTo(null);                     // 창을 화면 가운데에 배치

        // 4줄 2칸짜리 격자 패널 (가로 간격 5, 세로 간격 5) — 아이디 저장 줄 추가로 3줄 → 4줄
        JPanel panel = new JPanel(new GridLayout(4, 2, 5, 5)); // 4줄 2칸 격자 패널
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15)); // 가장자리 여백

        idField = new JTextField(); // 아이디 입력칸 생성
        pwField = new JPasswordField(); // 비밀번호 입력칸 생성
        JButton loginButton = new JButton("로그인"); // 로그인 버튼 생성

        panel.add(new JLabel("아이디(학번)")); // '아이디(학번)' 글자 추가
        panel.add(idField); // idField를 panel에 추가
        panel.add(new JLabel("비밀번호")); // '비밀번호' 글자 추가
        panel.add(pwField); // pwField를 panel에 추가
        panel.add(new JLabel(""));   // 빈 칸 (체크 상자를 오른쪽에 두려고)
        saveIdBox = new JCheckBox("아이디 저장"); // 아이디 저장 체크 상자 생성
        panel.add(saveIdBox); // saveIdBox를 panel에 추가
        // ===== DB·공통 담당 코드 시작 =====
        // 처음 쓰는 사람이 "내 계정 + 새 팀"을 만드는 버튼 (원래 빈 칸이던 자리)
        JButton newTeamButton = new JButton("새 팀 만들기"); // 새 팀 만들기 버튼 생성
        panel.add(newTeamButton); // newTeamButton를 panel에 추가
        // ===== DB·공통 담당 코드 끝 =====
        panel.add(loginButton); // loginButton를 panel에 추가

        add(panel); // 창에 패널 추가

        // ===== 아이디 저장 (로그인·팀원 담당) =====
        // 지난번에 저장한 아이디가 있으면 아이디 칸에 미리 채워 둔다
        // PREFS.get(키, 기본값): 저장된 값이 없으면 기본값("")을 돌려준다
        // 흐름 [아이디 저장 1] 창을 열 때 저장된 아이디 불러오기
        String savedId = PREFS.get(KEY_SAVED_ID, ""); // 저장된 아이디 읽기
        if (!savedId.isEmpty()) { // 저장된 아이디가 있으면
            idField.setText(savedId); // 아이디 칸에 채우기
            saveIdBox.setSelected(true); // 체크 상자도 체크된 상태로
            // 창이 뜬 뒤 바로 비밀번호를 칠 수 있게 커서를 비밀번호 칸에 둔다
            // invokeLater: 창이 화면에 다 그려진 다음에 실행하도록 예약
            SwingUtilities.invokeLater(() -> pwField.requestFocusInWindow()); // 비밀번호 칸에 커서
        }

        // 버튼을 누르면 doLogin() 실행
        // e -> doLogin() 은 람다식: "이벤트 e가 오면 doLogin()을 실행"하는 ActionListener를 짧게 쓴 문법
        // (new ActionListener() { public void actionPerformed(ActionEvent e) { doLogin(); } } 와 같은 뜻)
        loginButton.addActionListener(e -> doLogin()); // 버튼 클릭 → doLogin() (람다식)
        // 비밀번호 칸에서 Enter를 눌러도 doLogin() 실행
        pwField.addActionListener(e -> doLogin()); // 비밀번호 칸에서 Enter → doLogin()

        // ===== DB·공통 담당 코드 시작 =====
        // 흐름 [팀 만들기 1] [새 팀 만들기] → TeamCreateDialog.show(), 만든 아이디를 아이디 칸에 채움
        newTeamButton.addActionListener(e -> { // 버튼 클릭 (람다식)
            String createdId = TeamCreateDialog.show(this, conn); // 입력창 띄우기 (취소하면 null)
            if (createdId != null) { // 팀을 만들었으면
                idField.setText(createdId); // 아이디 칸에 채우기
                pwField.setText(""); // 비밀번호 칸 비우기
                pwField.requestFocusInWindow(); // 바로 비밀번호를 칠 수 있게 커서 이동
            }
        });
        // ===== DB·공통 담당 코드 끝 =====
    }

    // 로그인 처리: 입력값 확인 → DB 조회 → 결과에 따라 화면 이동
    // 흐름 [시작 7] 로그인 버튼이나 Enter를 누르면 여기가 실행됨
    private void doLogin() { // 로그인 처리 메서드
        String loginId = idField.getText().trim(); // 앞뒤 공백 제거

        char[] pwChars = pwField.getPassword(); // 비밀번호를 char 배열로 꺼냄
        String loginPw = new String(pwChars);      // 문자열로 변환
        Arrays.fill(pwChars, '\0');                // 보안을 위해 배열을 지움

        // 빈 칸이면 안내 후 종료
        if (loginId.isEmpty() || loginPw.isEmpty()) { // 둘 중 하나라도 비었으면
            JOptionPane.showMessageDialog(this, "아이디와 비밀번호를 입력하세요."); // 안내 팝업
            return; // 메서드 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작
            // UserDAO.login: 맞으면 이름, 틀리면 null
            // 흐름 [시작 8] 아이디·비밀번호 확인 → UserDAO.login()으로 이동
            String name = UserDAO.login(conn, loginId, loginPw); // DB로 확인: 맞으면 이름, 틀리면 null

            if (name != null) { // 이름이 있으면 로그인 성공
                // ===== DB·공통 담당 코드 시작 =====
                // 로그인한 사람을 기억해 둔다 (메모장 · 포스트잇 · 문서의 작성자 기록용)
                // 흐름 [시작 10] 로그인한 사람 번호를 찾아 LoginUser에 저장
                int userId = UserDAO.findUserId(conn, loginId); // UserDAO.findUserId(): 사용자 번호 찾기
                LoginUser.login(userId, name); // LoginUser.login(): 로그인 정보 저장
                // ===== DB·공통 담당 코드 끝 =====

                // ===== 아이디 저장 (로그인·팀원 담당) =====
                // 로그인에 성공했을 때만 저장한다 (틀린 아이디가 저장되지 않게)
                // 흐름 [아이디 저장 2] 체크했으면 저장, 체크를 풀었으면 지움
                saveLoginId(loginId); // saveLoginId(): 아이디 저장 또는 삭제

                JOptionPane.showMessageDialog(this, name + "님 환영합니다!"); // 환영 팝업
                // 흐름 [시작 11] 통합 화면 생성 → MainFrame 생성자로 이동
                new MainFrame(conn).setVisible(true); // 대시보드·업무·팀원·자료 통합 화면 열기
                dispose();                            // 로그인 창 닫기
            } else {
                JOptionPane.showMessageDialog(this, // 실패 팝업
                        "아이디 또는 비밀번호가 틀렸습니다.", // 실패 안내 글자
                        "로그인 실패", JOptionPane.ERROR_MESSAGE); // 제목과 오류 아이콘
                pwField.setText(""); // 비밀번호 칸 비우기
            }
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, // DB 오류 팝업
                    "DB 오류: " + e.getMessage(), // 오류 내용
                    "오류", JOptionPane.ERROR_MESSAGE); // 제목과 오류 아이콘
        }
    }

    // ===== 아이디 저장 (로그인·팀원 담당) =====
    // 체크 상자가 체크돼 있으면 아이디를 저장하고, 아니면 저장된 아이디를 지우는 메서드
    private void saveLoginId(String loginId) { // 아이디 저장·삭제 메서드
        try { // 오류가 날 수 있는 코드 시작
            if (saveIdBox.isSelected()) { // 체크돼 있으면
                PREFS.put(KEY_SAVED_ID, loginId); // 아이디 저장 (키, 값)
            } else { // 체크가 풀려 있으면
                PREFS.remove(KEY_SAVED_ID); // 저장된 아이디 지우기
            }
        } catch (Exception e) { // 저장이 안 되는 컴퓨터여도 로그인은 계속되게 한다
            System.out.println("아이디 저장 실패: " + e.getMessage()); // 콘솔에만 알림
        }
    }
}
