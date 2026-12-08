package teamproject.common;

import java.awt.Component;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.SQLException;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

public class TeamCreateDialog {

    public static String show(Component parent, Connection conn) {
        JTextField teamNameField = new JTextField(20);
        JTextField descField = new JTextField();
        JTextField nameField = new JTextField();
        JTextField idField = new JTextField();
        JPasswordField pwField = new JPasswordField();
        JPasswordField pwCheckField = new JPasswordField();

        JPanel panel = new JPanel(new GridLayout(7, 2, 5, 5));
        panel.add(new JLabel("팀 이름"));
        panel.add(teamNameField);
        panel.add(new JLabel("팀 설명 (선택)"));
        panel.add(descField);
        panel.add(new JLabel("── 팀장(내) 계정 ──"));
        panel.add(new JLabel(""));
        panel.add(new JLabel("이름"));
        panel.add(nameField);
        panel.add(new JLabel("아이디(학번)"));
        panel.add(idField);
        panel.add(new JLabel("비밀번호"));
        panel.add(pwField);
        panel.add(new JLabel("비밀번호 확인"));
        panel.add(pwCheckField);

        while (true) {
            // 흐름 [팀 만들기 2] 입력창 → 확인을 누르면 아래에서 검사
            int result = JOptionPane.showConfirmDialog(parent, panel, "새 팀 만들기",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) {
                return null;
            }

            String teamName = teamNameField.getText().trim();
            String desc = descField.getText().trim();
            String name = nameField.getText().trim();
            String loginId = idField.getText().trim();
            String pw = new String(pwField.getPassword());
            String pwCheck = new String(pwCheckField.getPassword());

            if (teamName.isEmpty() || teamName.length() > 50) {
                JOptionPane.showMessageDialog(parent, "팀 이름은 1~50자로 입력하세요.");
                continue;
            }
            if (name.isEmpty() || name.length() > 30) {
                JOptionPane.showMessageDialog(parent, "이름은 1~30자로 입력하세요.");
                continue;
            }
            if (loginId.isEmpty() || loginId.length() > 20) {
                JOptionPane.showMessageDialog(parent, "아이디(학번)는 1~20자로 입력하세요.");
                continue;
            }
            if (pw.length() < 4 || pw.length() > 100) {
                JOptionPane.showMessageDialog(parent, "비밀번호는 4~100자로 입력하세요.");
                continue;
            }
            if (!pw.equals(pwCheck)) {
                JOptionPane.showMessageDialog(parent, "비밀번호 확인이 일치하지 않습니다.");
                pwCheckField.setText("");
                continue;
            }

            try {
                // 흐름 [팀 만들기 3] 아이디 중복 확인 → TeamDAO.loginIdExists()
                if (TeamDAO.loginIdExists(conn, loginId)) {
                    JOptionPane.showMessageDialog(parent, "이미 사용 중인 아이디입니다.\n이미 계정이 있다면 팀장에게 팀원 등록을 요청하세요.");
                    continue;
                }

                // 흐름 [팀 만들기 4] 계정 + 팀 + 소속을 한 번에 저장 → TeamDAO.createTeamWithLeader()
                int teamId = TeamDAO.createTeamWithLeader(conn, teamName, desc, loginId, pw, name);
                JOptionPane.showMessageDialog(parent,
                        "\"" + teamName + "\" 팀을 만들었습니다. (" + teamId + "번 팀)\n"
                        + "방금 만든 아이디로 로그인하세요.\n팀원은 로그인 후 [팀원 관리] 탭에서 등록할 수 있습니다.");
                return loginId;
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(parent, "팀 만들기 실패: " + e.getMessage());
                return null;
            }
        }
    }
}
