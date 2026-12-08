package teamproject.progress;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import teamproject.task.TaskDAO;

public class InlineProgressPanel extends JPanel
        implements ActionListener {

    private Connection conn;
    private int teamId;
    private DefaultTableModel taskModel;
    private InlineProgressData data;
    private JComboBox<InlineProgressData.Person> personBox;
    private JProgressBar teamBar;
    private JProgressBar personBar;
    private JButton refreshButton;
    private JLabel notice;
    private int deadlineColumn;
    private boolean updating = false;

    public static InlineProgressPanel attach(JFrame frame, Connection conn,
            DefaultTableModel taskModel, int teamId) {
        InlineProgressPanel panel = new InlineProgressPanel(conn, taskModel, teamId);
        frame.add(panel, BorderLayout.NORTH);
        frame.revalidate();
        return panel;
    }

    public InlineProgressPanel(Connection conn, DefaultTableModel taskModel, int teamId) {
        this.conn = conn;
        this.taskModel = taskModel;
        this.teamId = teamId;
        setLayout(new BorderLayout(8, 4));
        setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        personBox = new JComboBox<InlineProgressData.Person>();
        teamBar = new JProgressBar(0, 100);
        personBar = new JProgressBar(0, 100);
        teamBar.setStringPainted(true);
        personBar.setStringPainted(true);
        refreshButton = new JButton("새로고침");
        notice = new JLabel(" ");

        JPanel labels = new JPanel(new GridLayout(2, 1, 0, 4));
        labels.add(new JLabel(teamId + "번 팀 전체 진행률"));
        JPanel personal = new JPanel(new BorderLayout(4, 0));
        personal.add(new JLabel("개인"), BorderLayout.WEST);
        personal.add(personBox, BorderLayout.CENTER);
        labels.add(personal);
        JPanel bars = new JPanel(new GridLayout(2, 1, 0, 4));
        bars.add(teamBar);
        bars.add(personBar);
        add(labels, BorderLayout.WEST);
        add(bars, BorderLayout.CENTER);
        add(refreshButton, BorderLayout.EAST);
        add(notice, BorderLayout.SOUTH);

        deadlineColumn = taskModel.getColumnCount();
        taskModel.addColumn("마감 안내");
        personBox.addActionListener(this);
        refreshButton.addActionListener(this);
        reload();
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        if (updating) {
            return;
        }
        if (event.getSource() == personBox) {
            showProgress();
        } else if (event.getSource() == refreshButton) {
            refresh();
        }
    }

    public void refresh() {
        try {
            // 흐름 [업무 9] 업무 표를 DB에서 다시 채우고 → reload()로 진행률 계산
            TaskDAO.loadTasks(conn, taskModel, teamId);
            reload();
        } catch (SQLException ex) {
            notice.setText("조회 실패 · 기존 값은 최신이 아닐 수 있음");
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void reload() {
        updating = true;
        try {
            int selectedId = -1;
            InlineProgressData.Person selected;
            selected = (InlineProgressData.Person) personBox.getSelectedItem();
            if (selected != null) {
                selectedId = selected.getUserId();
            }
            // 흐름 [업무 10] 팀원·업무를 DB에서 읽음 → InlineProgressDAO.load()로 이동
            data = InlineProgressDAO.load(conn, teamId);
            personBox.removeAllItems();
            for (int i = 0; i < data.getPeople().size(); i++) {
                InlineProgressData.Person person = data.getPeople().get(i);
                personBox.addItem(person);
                if (person.getUserId() == selectedId) {
                    personBox.setSelectedItem(person);
                }
            }
            // 흐름 [업무 12] 마감 안내 열을 채우고, 다음 줄 showProgress()로 막대를 그림
            showDeadlines();
            showProgress();
        } catch (SQLException ex) {
            notice.setText("진행률 조회 실패 · 새로고침 필요");
            JOptionPane.showMessageDialog(this, ex.getMessage());
        } finally {
            updating = false;
        }
    }

    private void showProgress() {
        if (data == null) {
            return;
        }
        setBar(teamBar, 0);
        int userId = -1;
        InlineProgressData.Person selected;
        selected = (InlineProgressData.Person) personBox.getSelectedItem();
        if (selected != null) {
            userId = selected.getUserId();
        }
        setBar(personBar, userId);

        int todayCount = 0;
        int lateCount = 0;
        LocalDate today = LocalDate.now();
        for (int i = 0; i < data.getTasks().size(); i++) {
            InlineProgressData.Task task = data.getTasks().get(i);
            if (!"완료".equals(task.getStatus()) && task.getDueDate() != null) {
                if (task.getDueDate().equals(today)) {
                    todayCount++;
                } else if (task.getDueDate().isBefore(today)) {
                    lateCount++;
                }
            }
        }
        notice.setText(teamId + "번 팀 · 오늘 마감 " + todayCount + "개 / 지연 "
                + lateCount + "개   |   업무 변경 후 새로고침을 눌러 주세요");
    }

    private void setBar(JProgressBar bar, int userId) {
        int total = data.getTotalCount(userId);
        int completed = data.getCompletedCount(userId);
        int percent = data.getPercent(userId);
        bar.setValue(percent);
        if (total == 0) {
            bar.setString("0% (업무 없음)");
        } else {
            bar.setString(percent + "% (" + completed + "/" + total + "개 완료)");
        }
    }

    private void showDeadlines() {
        for (int row = 0; row < taskModel.getRowCount(); row++) {
            Object dateValue = taskModel.getValueAt(row, 3);
            String status = String.valueOf(taskModel.getValueAt(row, 4));
            LocalDate dueDate = null;
            String message;
            try {
                if (dateValue != null) {
                    dueDate = LocalDate.parse(dateValue.toString());
                }
                message = InlineProgressData.getDeadline(status, dueDate, LocalDate.now());
            } catch (DateTimeParseException ex) {
                message = "날짜 확인 필요";
            }
            taskModel.setValueAt(message, row, deadlineColumn);
        }
    }
}
