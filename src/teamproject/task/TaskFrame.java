package teamproject.task;

import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableCellRenderer;
import javax.swing.SwingUtilities;

import java.sql.Connection;
import java.sql.SQLException;
import javax.swing.JOptionPane;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import teamproject.progress.InlineProgressPanel;
import teamproject.member.MemberFrame;

public class TaskFrame extends JFrame {

    private JTable taskTable;
    private DefaultTableModel tableModel;

    private Connection conn;

    private int teamId;

    private InlineProgressPanel progressPanel;

    public TaskFrame(Connection conn, int teamId) throws SQLException{

        this.conn = conn;
        this.teamId = teamId;

        setTitle("팀프로젝트 관리 프로그램");
        setSize(800, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        String[] columns = {
        		"번호", "업무명", "담당자", "마감일", "상태"
        };
    
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        taskTable = new JTable(tableModel);
        
        JScrollPane scrollPane = new JScrollPane(taskTable);
        
        taskTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    try {
                        System.out.println("더블클릭 감지");
                        MemberFrame frame = new MemberFrame(conn, teamId);
                        frame.setVisible(true);
                    } catch (SQLException ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(TaskFrame.this, ex.getMessage());
                    }
                }
            }
        });

        add(scrollPane, BorderLayout.CENTER);

        JButton addButton = new JButton("업무 등록");
        JButton updateButton = new JButton("업무 수정");
        JButton deleteButton = new JButton("업무 삭제");
        JButton completeButton = new JButton("완료 처리");

        // 흐름 [업무 1] [업무 등록] 버튼 → registerTask() 실행
        addButton.addActionListener(e -> registerTask());
        updateButton.addActionListener(e -> updateTask());
        deleteButton.addActionListener(e -> deleteTask());
        completeButton.addActionListener(e -> completeTask());

        JPanel buttonPanel = new JPanel(new FlowLayout());
        buttonPanel.add(addButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(completeButton);

        add(buttonPanel, BorderLayout.SOUTH);
        // 흐름 [업무 0] 화면을 만들 때 업무 목록을 처음 채움 → TaskDAO.loadTasks()
        TaskDAO.loadTasks(conn, tableModel, teamId);
        progressPanel = InlineProgressPanel.attach(this, conn, tableModel, teamId);

        tableModel.addTableModelListener(e -> SwingUtilities.invokeLater(this::fitColumns));
        fitColumns();
    }

    public void reload() {
        // 흐름 [업무 8] 진행률 패널의 refresh()로 이동
        progressPanel.refresh();
    }

    private void fitColumns() {

        for (int col = 0; col < taskTable.getColumnCount(); col++) {

            TableColumn column = taskTable.getColumnModel().getColumn(col);

            TableCellRenderer headerRenderer = taskTable.getTableHeader().getDefaultRenderer();
            int width = headerRenderer.getTableCellRendererComponent(
                    taskTable, column.getHeaderValue(), false, false, -1, col)
                    .getPreferredSize().width;

            for (int row = 0; row < taskTable.getRowCount(); row++) {
                TableCellRenderer renderer = taskTable.getCellRenderer(row, col);
                int cellWidth = taskTable.prepareRenderer(renderer, row, col)
                        .getPreferredSize().width;
                width = Math.max(width, cellWidth);
            }

            column.setPreferredWidth(width + 20);
        }
    }

    private int getSelectedTaskId() {

        int selectedRow = taskTable.getSelectedRow();

        if (selectedRow == -1) {
            return -1;
        }

        return Integer.parseInt(tableModel.getValueAt(selectedRow, 0).toString());
    }

    private void registerTask() {

        try {
            // 흐름 [업무 2] 입력창 띄우기 → showTaskInputDialog()로 이동
            TaskDAO.TaskInfo input = showTaskInputDialog("업무 등록", null);

            if (input == null) {
                return;
            }

            // 흐름 [업무 5] DB에 INSERT → TaskDAO.insertTask()로 이동
            TaskDAO.insertTask(
                    conn, teamId,
                    input.getTitle(), input.getDescription(),
                    input.getAssigneeId(), input.getStatus(), input.getDueDate()
            );

            JOptionPane.showMessageDialog(this, "업무 등록 성공!");

            // 흐름 [업무 7] 표·진행률 새로 읽기 → reload()
            reload();

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "업무 등록 실패: " + e.getMessage());
        }
    }

    private void updateTask() {

        int taskId = getSelectedTaskId();

        if (taskId == -1) {
            JOptionPane.showMessageDialog(this, "수정할 업무를 선택하세요.");
            return;
        }

        try {
            TaskDAO.TaskInfo old = TaskDAO.findTask(conn, taskId);

            if (old == null) {
                JOptionPane.showMessageDialog(this, "이미 삭제된 업무입니다.");
                reload();
                return;
            }

            TaskDAO.TaskInfo input = showTaskInputDialog("업무 수정", old);

            if (input == null) {
                return;
            }

            boolean updated = TaskDAO.updateTask(
                    conn, taskId,
                    input.getTitle(), input.getDescription(),
                    input.getAssigneeId(), input.getStatus(), input.getDueDate()
            );

            if (updated) {
                JOptionPane.showMessageDialog(this, "업무 수정 성공!");
            } else {
                JOptionPane.showMessageDialog(this, "이미 삭제되었거나 존재하지 않는 업무입니다.");
            }

            reload();

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "업무 수정 실패: " + e.getMessage());
        }
    }

    private void deleteTask() {

        int taskId = getSelectedTaskId();

        if (taskId == -1) {
            JOptionPane.showMessageDialog(this, "삭제할 업무를 선택하세요.");
            return;
        }

        int result = JOptionPane.showConfirmDialog(
                this,
                "선택한 업무를 삭제하시겠습니까?",
                "업무 삭제",
                JOptionPane.YES_NO_OPTION
        );

        if (result != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            TaskDAO.deleteTask(conn, taskId);

            JOptionPane.showMessageDialog(this, "업무가 삭제되었습니다.");

            reload();

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "삭제 오류: " + e.getMessage());
        }
    }

    private void completeTask() {

        int taskId = getSelectedTaskId();

        if (taskId == -1) {
            JOptionPane.showMessageDialog(this, "완료 처리할 업무를 선택하세요.");
            return;
        }

        try {
            // 흐름 [업무 완료] 상태만 '완료'로 바꿈 → TaskDAO.updateTaskStatus()
            TaskDAO.updateTaskStatus(conn, taskId, TaskDAO.STATUS_DONE);

            JOptionPane.showMessageDialog(this, "완료 처리되었습니다.");

            reload();

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "완료 처리 오류: " + e.getMessage());
        }
    }

    private TaskDAO.TaskInfo showTaskInputDialog(String dialogTitle, TaskDAO.TaskInfo old)
            throws SQLException {

        // 흐름 [업무 3] 담당자 후보(팀원)를 DB에서 읽음 → TaskDAO.getTeamMembers()
        List<TaskDAO.Assignee> members = TaskDAO.getTeamMembers(conn, teamId);

        if (members.isEmpty()) {
            JOptionPane.showMessageDialog(this, "이 팀에 등록된 팀원이 없어 담당자를 지정할 수 없습니다.");
            return null;
        }

        JTextField titleField = new JTextField(20);
        JTextArea descArea = new JTextArea(3, 20);
        JComboBox<TaskDAO.Assignee> assigneeBox =
                new JComboBox<>(members.toArray(new TaskDAO.Assignee[0]));
        JTextField dueField = new JTextField(10);
        JComboBox<String> statusBox = new JComboBox<>(TaskDAO.STATUS_LIST);

        if (old != null) {
            titleField.setText(old.getTitle());
            descArea.setText(old.getDescription() == null ? "" : old.getDescription());
            dueField.setText(old.getDueDate().toString());
            statusBox.setSelectedItem(old.getStatus());

            for (TaskDAO.Assignee a : members) {
                if (a.getUserId() == old.getAssigneeId()) {
                    assigneeBox.setSelectedItem(a);
                    break;
                }
            }
        }

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(3, 3, 3, 3);
        g.fill = GridBagConstraints.HORIZONTAL;

        addInputRow(panel, g, 0, "업무명 *", titleField);
        addInputRow(panel, g, 1, "설명", new javax.swing.JScrollPane(descArea));
        addInputRow(panel, g, 2, "담당자 *", assigneeBox);
        addInputRow(panel, g, 3, "마감일 * (yyyy-MM-dd)", dueField);
        addInputRow(panel, g, 4, "상태", statusBox);

        // 흐름 [업무 4] 입력값 검사. 통과하면 TaskInfo 객체를 돌려줌 → 다시 registerTask()
        while (true) {

            int result = JOptionPane.showConfirmDialog(
                    this,
                    panel,
                    dialogTitle,
                    JOptionPane.OK_CANCEL_OPTION
            );

            if (result != JOptionPane.OK_OPTION) {
                return null;
            }

            String title = titleField.getText().trim();
            String description = descArea.getText().trim();
            String dueText = dueField.getText().trim();

            if (title.isEmpty()) {
                JOptionPane.showMessageDialog(this, "업무명을 입력하세요.");
                continue;
            }
            if (title.length() > 100) {
                JOptionPane.showMessageDialog(this, "업무명은 100자 이하로 입력하세요.");
                continue;
            }

            if (dueText.isEmpty()) {
                JOptionPane.showMessageDialog(this, "마감일을 입력하세요.");
                continue;
            }

            LocalDate dueDate;
            try {
                dueDate = LocalDate.parse(dueText);
            } catch (DateTimeParseException e) {
                JOptionPane.showMessageDialog(this, "마감일 형식이 올바르지 않습니다. 예) 2026-12-31");
                continue;
            }

            if (old == null && dueDate.isBefore(LocalDate.now())) {
                JOptionPane.showMessageDialog(this, "마감일은 오늘 이후로 설정하세요.");
                continue;
            }

            TaskDAO.Assignee assignee = (TaskDAO.Assignee) assigneeBox.getSelectedItem();

            return new TaskDAO.TaskInfo(
                    old == null ? 0 : old.getTaskId(),
                    title,
                    description,
                    assignee.getUserId(),
                    (String) statusBox.getSelectedItem(),
                    dueDate
            );
        }
    }

    private void addInputRow(JPanel panel, GridBagConstraints g, int row,
                             String label, java.awt.Component field) {
        g.gridy = row;
        g.gridx = 0; g.weightx = 0; panel.add(new JLabel(label), g);
        g.gridx = 1; g.weightx = 1; panel.add(field, g);
    }
}
