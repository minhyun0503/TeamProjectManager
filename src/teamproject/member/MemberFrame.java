package teamproject.member;

import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;

import java.sql.Connection;
import java.sql.SQLException;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JPasswordField;
import javax.swing.JLabel;
import javax.swing.JComboBox;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.FlowLayout;

import teamproject.login.MyInfoDialog;

public class MemberFrame extends JFrame {
	
	private Connection conn;

	private int teamId;

	private JButton addButton;
	private JButton updateButton;
	private JButton deleteButton;

    private JTable memberTable;

    private DefaultTableModel tableModel;

    public MemberFrame(Connection conn, int teamId) throws SQLException {
    	
    	this.conn = conn;
    	this.teamId = teamId;

        setTitle("팀프로젝트 팀원 관리");

        setSize(800, 500);

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        setLocationRelativeTo(null);

        String[] columns = {
            "회원 번호", "아이디", "이름",
            "학번", "역할", "가입일"
        };

        tableModel = new DefaultTableModel(columns, 0);

        memberTable = new JTable(tableModel);
        memberTable.setDefaultEditor(Object.class, null);

        JScrollPane scrollPane = new JScrollPane(memberTable);

        addButton = new JButton("팀원 등록");

        // 흐름 [팀원 1] [팀원 등록] 버튼 → registerMember()
        addButton.addActionListener(e -> registerMember());

        add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout());

        updateButton = new JButton("팀원 수정");

        updateButton.addActionListener(e -> updateMember());
        
        deleteButton = new JButton("팀원 삭제");

        deleteButton.addActionListener(e -> deleteMember());

        buttonPanel.add(addButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);

        JButton myInfoButton = new JButton("내 정보");
        // 흐름 [내 정보 0] [내 정보] 버튼 → MyInfoDialog.open()
        myInfoButton.addActionListener(e -> openMyInfo());
        buttonPanel.add(myInfoButton);

        add(buttonPanel, BorderLayout.SOUTH);

        MemberDAO.loadMembers(conn, tableModel, teamId);
    }

    private void registerMember() {

        JTextField loginIdField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JTextField nameField = new JTextField();

        String[] roles = {"조원", "부조장", "팀장"};
        JComboBox<String> roleBox = new JComboBox<>(roles);

        JPanel panel = new JPanel(new GridLayout(4, 2, 5, 5));

        panel.add(new JLabel("아이디(학번):"));
        panel.add(loginIdField);

        panel.add(new JLabel("비밀번호:"));
        panel.add(passwordField);

        panel.add(new JLabel("이름:"));
        panel.add(nameField);
        
        panel.add(new JLabel("역할:"));
        panel.add(roleBox);

        // 흐름 [팀원 2] 입력창을 띄우고 값을 확인
        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "팀원 등록",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String loginId = loginIdField.getText().trim();
        String password = new String(passwordField.getPassword());
        String name = nameField.getText().trim();
        String role = (String) roleBox.getSelectedItem();

        if (loginId.isEmpty() || password.isEmpty()
                || name.isEmpty()) {

            JOptionPane.showMessageDialog(this, "모든 항목을 입력하세요.");
            return;
        }

        try {

            // 흐름 [팀원 3] DB 등록 → MemberDAO.insertMember()로 이동
            MemberDAO.insertMember(
                    conn, teamId, loginId,
                    password, name, role
            );

            JOptionPane.showMessageDialog(this, "팀원 등록 성공!");

            // 흐름 [팀원 5] 표 다시 채우기 → MemberDAO.loadMembers()
            MemberDAO.loadMembers(conn, tableModel, teamId);

        } catch (SQLException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "팀원 등록 실패: " + e.getMessage()
            );
        }
    }

    private void updateMember() {

        int selectedRow = memberTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "수정할 팀원을 선택하세요.");
            return;
        }

        int userId = Integer.parseInt(
        	    tableModel.getValueAt(selectedRow, 0).toString()
        	);

        String oldName = tableModel.getValueAt(selectedRow, 2).toString();
        String oldStudentNo = tableModel.getValueAt(selectedRow, 3).toString();
        String oldRole = tableModel.getValueAt(selectedRow, 4).toString();

        JTextField nameField = new JTextField(oldName);
        JTextField studentNoField = new JTextField(oldStudentNo);

        String[] roles = {"조원", "부조장", "팀장"};
        JComboBox<String> roleBox = new JComboBox<>(roles);

        roleBox.setSelectedItem(oldRole);

        JPanel panel = new JPanel(new GridLayout(3, 2, 5, 5));

        panel.add(new JLabel("이름:"));
        panel.add(nameField);

        panel.add(new JLabel("역할:"));
        panel.add(roleBox);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "팀원 정보 수정",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String name = nameField.getText().trim();
        String role = (String) roleBox.getSelectedItem();
        String studentNo = studentNoField.getText().trim();

        if (name.isEmpty() || studentNo.isEmpty()) {
            JOptionPane.showMessageDialog(this, "모든 항목을 입력하세요.");
            return;
        }

        try {

            MemberDAO.updateMember(
                    conn, teamId, userId,
                    name, studentNo, role
            );

            JOptionPane.showMessageDialog(this, "팀원 정보 수정 성공!");

            MemberDAO.loadMembers(conn, tableModel, teamId);

        } catch (SQLException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "팀원 수정 실패: " + e.getMessage()
            );
        }
    }
    private void deleteMember() {

        int selectedRow = memberTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "삭제할 팀원을 선택하세요.");
            return;
        }

        int userId = Integer.parseInt(
        	    tableModel.getValueAt(selectedRow, 0).toString()
        	);

        int result = JOptionPane.showConfirmDialog(
            this,
            "선택한 팀원을 삭제하시겠습니까?",
            "팀원 삭제",
            JOptionPane.YES_NO_OPTION
        );

        if (result != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            MemberDAO.deleteMember(conn, teamId, userId);

            JOptionPane.showMessageDialog(this, "팀원이 삭제되었습니다.");

            MemberDAO.loadMembers(conn, tableModel, teamId);

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "삭제 오류: " + e.getMessage());
        }
    }

    private void openMyInfo() {

        // 흐름 [내 정보 1] MyInfoDialog.open()으로 이동
        boolean changed = MyInfoDialog.open(this, conn);

        if (changed) {
            try {
                MemberDAO.loadMembers(conn, tableModel, teamId);
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(this, "팀원 목록 새로고침 실패: " + e.getMessage());
            }
        }
    }
}

