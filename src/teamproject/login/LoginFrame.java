package teamproject.login;

import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.prefs.Preferences;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import teamproject.common.LoginUser;
import teamproject.common.MainFrame;
import teamproject.common.TeamCreateDialog;

public class LoginFrame extends JFrame {

    private final Connection conn;
    private JTextField idField;
    private JPasswordField pwField;

    private static final Preferences PREFS = Preferences.userNodeForPackage(LoginFrame.class);
    private static final String KEY_SAVED_ID = "savedLoginId";
    private JCheckBox saveIdBox;

    // 흐름 [시작 6] 로그인 창을 만들고 버튼·Enter에 doLogin()을 연결
    public LoginFrame(Connection conn) {
        this.conn = conn;

        setTitle("로그인");
        setSize(320, 220);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridLayout(4, 2, 5, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        idField = new JTextField();
        pwField = new JPasswordField();
        JButton loginButton = new JButton("로그인");

        panel.add(new JLabel("아이디(학번)"));
        panel.add(idField);
        panel.add(new JLabel("비밀번호"));
        panel.add(pwField);
        panel.add(new JLabel(""));
        saveIdBox = new JCheckBox("아이디 저장");
        panel.add(saveIdBox);
        JButton newTeamButton = new JButton("새 팀 만들기");
        panel.add(newTeamButton);
        panel.add(loginButton);

        add(panel);

        // 흐름 [아이디 저장 1] 창을 열 때 저장된 아이디 불러오기
        String savedId = PREFS.get(KEY_SAVED_ID, "");
        if (!savedId.isEmpty()) {
            idField.setText(savedId);
            saveIdBox.setSelected(true);
            SwingUtilities.invokeLater(() -> pwField.requestFocusInWindow());
        }

        loginButton.addActionListener(e -> doLogin());
        pwField.addActionListener(e -> doLogin());

        // 흐름 [팀 만들기 1] [새 팀 만들기] → TeamCreateDialog.show(), 만든 아이디를 아이디 칸에 채움
        newTeamButton.addActionListener(e -> {
            String createdId = TeamCreateDialog.show(this, conn);
            if (createdId != null) {
                idField.setText(createdId);
                pwField.setText("");
                pwField.requestFocusInWindow();
            }
        });
    }

    // 흐름 [시작 7] 로그인 버튼이나 Enter를 누르면 여기가 실행됨
    private void doLogin() {
        String loginId = idField.getText().trim();

        char[] pwChars = pwField.getPassword();
        String loginPw = new String(pwChars);
        Arrays.fill(pwChars, '\0');

        if (loginId.isEmpty() || loginPw.isEmpty()) {
            JOptionPane.showMessageDialog(this, "아이디와 비밀번호를 입력하세요.");
            return;
        }

        try {
            // 흐름 [시작 8] 아이디·비밀번호 확인 → UserDAO.login()으로 이동
            String name = UserDAO.login(conn, loginId, loginPw);

            if (name != null) {
                // 흐름 [시작 10] 로그인한 사람 번호를 찾아 LoginUser에 저장
                int userId = UserDAO.findUserId(conn, loginId);
                LoginUser.login(userId, name);

                // 흐름 [아이디 저장 2] 체크했으면 저장, 체크를 풀었으면 지움
                saveLoginId(loginId);

                JOptionPane.showMessageDialog(this, name + "님 환영합니다!");
                // 흐름 [시작 11] 통합 화면 생성 → MainFrame 생성자로 이동
                new MainFrame(conn).setVisible(true);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this,
                        "아이디 또는 비밀번호가 틀렸습니다.",
                        "로그인 실패", JOptionPane.ERROR_MESSAGE);
                pwField.setText("");
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "DB 오류: " + e.getMessage(),
                    "오류", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveLoginId(String loginId) {
        try {
            if (saveIdBox.isSelected()) {
                PREFS.put(KEY_SAVED_ID, loginId);
            } else {
                PREFS.remove(KEY_SAVED_ID);
            }
        } catch (Exception e) {
            System.out.println("아이디 저장 실패: " + e.getMessage());
        }
    }
}
