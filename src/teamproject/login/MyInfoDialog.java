package teamproject.login;

import java.awt.Component;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import teamproject.common.LoginUser;

public class MyInfoDialog {

    private static final int MAX_NAME = 30;
    private static final int MIN_PASSWORD = 4;
    private static final int MAX_PASSWORD = 100;

    // 흐름 [내 정보 1] 팀원 관리 화면의 [내 정보] 버튼 → 여기
    public static boolean open(Component parent, Connection conn) {

        int userId = LoginUser.getUserId();

        if (userId == 0) {
            JOptionPane.showMessageDialog(parent, "로그인한 사용자 정보가 없습니다.");
            return false;
        }

        String[] info;
        try {
            info = UserDAO.findMyInfo(conn, userId);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(parent, "내 정보 조회 실패: " + e.getMessage());
            return false;
        }
        if (info == null) {
            JOptionPane.showMessageDialog(parent, "사용자 정보를 찾을 수 없습니다.");
            return false;
        }

        JTextField idField = new JTextField(info[0]);
        idField.setEditable(false);
        JTextField studentNoField = new JTextField(info[2]);
        studentNoField.setEditable(false);
        JTextField nameField = new JTextField(info[1]);

        JPasswordField currentPwField = new JPasswordField();
        JPasswordField newPwField = new JPasswordField();
        JPasswordField confirmPwField = new JPasswordField();

        JPanel panel = new JPanel(new GridLayout(7, 2, 5, 5));

        panel.add(new JLabel("아이디(학번):"));
        panel.add(idField);
        panel.add(new JLabel("학번:"));
        panel.add(studentNoField);
        panel.add(new JLabel("이름:"));
        panel.add(nameField);
        panel.add(new JLabel("현재 비밀번호 (필수):"));
        panel.add(currentPwField);
        panel.add(new JLabel("새 비밀번호:"));
        panel.add(newPwField);
        panel.add(new JLabel("새 비밀번호 확인:"));
        panel.add(confirmPwField);
        panel.add(new JLabel("※ 비밀번호를 안 바꾸려면"));
        panel.add(new JLabel("새 비밀번호 칸을 비워 두세요."));

        int result = JOptionPane.showConfirmDialog(
                parent,
                panel,
                "내 정보 · 비밀번호 변경",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (result != JOptionPane.OK_OPTION) {
            return false;
        }

        String newName = nameField.getText().trim();
        String currentPw = toText(currentPwField);
        String newPw = toText(newPwField);
        String confirmPw = toText(confirmPwField);

        if (newName.isEmpty()) {
            JOptionPane.showMessageDialog(parent, "이름을 입력하세요.");
            return false;
        }
        if (newName.length() > MAX_NAME) {
            JOptionPane.showMessageDialog(parent, "이름은 " + MAX_NAME + "자 이하로 입력하세요.");
            return false;
        }
        if (currentPw.isEmpty()) {
            JOptionPane.showMessageDialog(parent, "현재 비밀번호를 입력하세요.");
            return false;
        }

        boolean changePassword = !newPw.isEmpty() || !confirmPw.isEmpty();
        if (changePassword) {
            if (!newPw.equals(confirmPw)) {
                JOptionPane.showMessageDialog(parent, "새 비밀번호와 확인이 일치하지 않습니다.");
                return false;
            }
            if (newPw.length() < MIN_PASSWORD || newPw.length() > MAX_PASSWORD) {
                JOptionPane.showMessageDialog(parent,
                        "새 비밀번호는 " + MIN_PASSWORD + "자 이상 " + MAX_PASSWORD + "자 이하로 입력하세요.");
                return false;
            }
            if (newPw.equals(currentPw)) {
                JOptionPane.showMessageDialog(parent, "새 비밀번호가 현재 비밀번호와 같습니다.");
                return false;
            }
        }

        if (!changePassword && newName.equals(info[1])) {
            JOptionPane.showMessageDialog(parent, "바뀐 내용이 없습니다.");
            return false;
        }

        try {
            // 흐름 [내 정보 3] 저장 → UserDAO.updateMyInfo()로 이동
            boolean success = UserDAO.updateMyInfo(
                    conn, userId, currentPw,
                    newName, changePassword ? newPw : null);

            if (!success) {
                JOptionPane.showMessageDialog(parent,
                        "현재 비밀번호가 틀렸습니다.",
                        "변경 실패", JOptionPane.ERROR_MESSAGE);
                return false;
            }

            LoginUser.login(userId, newName);

            JOptionPane.showMessageDialog(parent,
                    changePassword ? "이름과 비밀번호가 변경되었습니다." : "이름이 변경되었습니다.");
            return true;

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(parent, "내 정보 변경 실패: " + e.getMessage());
            return false;
        }
    }

    private static String toText(JPasswordField field) {
        char[] chars = field.getPassword();
        String text = new String(chars);
        Arrays.fill(chars, '\0');
        return text;
    }
}
