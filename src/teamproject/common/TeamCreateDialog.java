package teamproject.common; // 이 파일이 속한 패키지

import java.awt.Component; // Component: 화면 부품의 공통 부모 클래스 (팝업을 띄울 기준 창)
import java.awt.GridLayout; // GridLayout: 격자(행·열) 배치
import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.SQLException; // SQLException: DB 관련 오류

import javax.swing.JLabel; // JLabel: 글자 표시
import javax.swing.JOptionPane; // JOptionPane: 팝업 창
import javax.swing.JPanel; // JPanel: 부품을 담는 판
import javax.swing.JPasswordField; // JPasswordField: 비밀번호 입력칸(글자 가림)
import javax.swing.JTextField; // JTextField: 한 줄 입력칸

// 새 팀 만들기 입력창 (로그인 화면의 [새 팀 만들기] 버튼에서 연다)
//  - 처음 쓰는 사람이 팀 정보 + 내 계정(팀장)을 입력하면 TeamDAO가 한 번에 저장한다.
//  - 일정·내 정보 화면처럼 JOptionPane + GridLayout 입력창을 쓰고,
//    잘못 입력하면 안내 후 입력창을 다시 띄운다 (입력한 값은 그대로 유지).
public class TeamCreateDialog { // 새 팀 만들기 입력창

    // 입력창을 띄우고, 팀을 만들면 만든 아이디를 돌려준다 (취소하면 null)
    // static: 객체를 만들지 않고 TeamCreateDialog.show(...) 로 바로 부른다
    public static String show(Component parent, Connection conn) { // 새 팀 만들기 입력창 메서드
        JTextField teamNameField = new JTextField(20); // 팀 이름 입력칸
        JTextField descField = new JTextField(); // 팀 설명 입력칸
        JTextField nameField = new JTextField(); // 내 이름 입력칸
        JTextField idField = new JTextField(); // 아이디(학번) 입력칸
        JPasswordField pwField = new JPasswordField(); // 비밀번호 입력칸
        JPasswordField pwCheckField = new JPasswordField(); // 비밀번호 확인 입력칸

        JPanel panel = new JPanel(new GridLayout(7, 2, 5, 5)); // 7줄 2칸 격자 패널
        panel.add(new JLabel("팀 이름")); // '팀 이름' 글자
        panel.add(teamNameField); // 팀 이름 입력칸
        panel.add(new JLabel("팀 설명 (선택)")); // '팀 설명' 글자
        panel.add(descField); // 팀 설명 입력칸
        panel.add(new JLabel("── 팀장(내) 계정 ──")); // 구분 글자
        panel.add(new JLabel("")); // 빈 칸
        panel.add(new JLabel("이름")); // '이름' 글자
        panel.add(nameField); // 이름 입력칸
        panel.add(new JLabel("아이디(학번)")); // '아이디(학번)' 글자
        panel.add(idField); // 아이디 입력칸
        panel.add(new JLabel("비밀번호")); // '비밀번호' 글자
        panel.add(pwField); // 비밀번호 입력칸
        panel.add(new JLabel("비밀번호 확인")); // '비밀번호 확인' 글자
        panel.add(pwCheckField); // 비밀번호 확인 입력칸

        while (true) { // 올바르게 입력할 때까지 반복
            // 흐름 [팀 만들기 2] 입력창 → 확인을 누르면 아래에서 검사
            int result = JOptionPane.showConfirmDialog(parent, panel, "새 팀 만들기", // 입력창 띄우기
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE); // 확인/취소, 아이콘 없음
            if (result != JOptionPane.OK_OPTION) { // 확인이 아니면
                return null; // 취소
            }

            String teamName = teamNameField.getText().trim(); // 팀 이름 (앞뒤 공백 제거)
            String desc = descField.getText().trim(); // 팀 설명
            String name = nameField.getText().trim(); // 이름
            String loginId = idField.getText().trim(); // 아이디
            String pw = new String(pwField.getPassword()); // 비밀번호 (char[] → String)
            String pwCheck = new String(pwCheckField.getPassword()); // 비밀번호 확인

            // ---- 입력값 검사 (DB 칸 길이에 맞춤) ----
            if (teamName.isEmpty() || teamName.length() > 50) { // teams.team_name VARCHAR(50)
                JOptionPane.showMessageDialog(parent, "팀 이름은 1~50자로 입력하세요."); // 안내
                continue; // 다시 입력
            }
            if (name.isEmpty() || name.length() > 30) { // users.name VARCHAR(30)
                JOptionPane.showMessageDialog(parent, "이름은 1~30자로 입력하세요."); // 안내
                continue; // 다시 입력
            }
            if (loginId.isEmpty() || loginId.length() > 20) { // users.student_no VARCHAR(20) (학번 칸에도 같이 저장)
                JOptionPane.showMessageDialog(parent, "아이디(학번)는 1~20자로 입력하세요."); // 안내
                continue; // 다시 입력
            }
            if (pw.length() < 4 || pw.length() > 100) { // users.password VARCHAR(100)
                JOptionPane.showMessageDialog(parent, "비밀번호는 4~100자로 입력하세요."); // 안내
                continue; // 다시 입력
            }
            if (!pw.equals(pwCheck)) { // 두 비밀번호가 다르면
                JOptionPane.showMessageDialog(parent, "비밀번호 확인이 일치하지 않습니다."); // 안내
                pwCheckField.setText(""); // 확인 칸만 비우기
                continue; // 다시 입력
            }

            try { // 오류가 날 수 있는 코드 시작
                // 흐름 [팀 만들기 3] 아이디 중복 확인 → TeamDAO.loginIdExists()
                if (TeamDAO.loginIdExists(conn, loginId)) { // 이미 있는 아이디면
                    JOptionPane.showMessageDialog(parent, "이미 사용 중인 아이디입니다.\n이미 계정이 있다면 팀장에게 팀원 등록을 요청하세요."); // 안내
                    continue; // 다시 입력
                }

                // 흐름 [팀 만들기 4] 계정 + 팀 + 소속을 한 번에 저장 → TeamDAO.createTeamWithLeader()
                int teamId = TeamDAO.createTeamWithLeader(conn, teamName, desc, loginId, pw, name); // 새 팀 만들기
                JOptionPane.showMessageDialog(parent, // 완료 안내
                        "\"" + teamName + "\" 팀을 만들었습니다. (" + teamId + "번 팀)\n" // 팀 이름과 번호
                        + "방금 만든 아이디로 로그인하세요.\n팀원은 로그인 후 [팀원 관리] 탭에서 등록할 수 있습니다."); // 다음 할 일
                return loginId; // 만든 아이디 반환 (로그인 화면 아이디 칸에 채우기용)
            } catch (SQLException e) { // DB 오류가 나면 여기로 옴 (TeamDAO에서 이미 rollback 함)
                JOptionPane.showMessageDialog(parent, "팀 만들기 실패: " + e.getMessage()); // 실패 안내
                return null; // 끝냄
            }
        }
    }
}
