package teamproject.common;

import java.awt.BorderLayout;
import java.awt.Component;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import teamproject.collab.BoardPanel;
import teamproject.dashboard.DashboardPanel;
import teamproject.collab.KanbanPanel;
import teamproject.material.MaterialPanel;
import teamproject.member.MemberFrame;
import teamproject.collab.MemoPanel;
import teamproject.collab.PagePanel;
import teamproject.collab.SchedulePanel;
import teamproject.task.TaskFrame;

public class MainFrame extends JFrame {

    private Connection conn;
    private int teamId;

    public MainFrame(Connection conn) {
        this.conn = conn;

        // 흐름 [팀 선택 1] 로그인한 사람이 속한 팀 중에서 볼 팀을 정함 → chooseTeam()
        this.teamId = chooseTeam();

        setTitle("팀 프로젝트 통합 관리 시스템  -  " + LoginUser.getTeamName()
                + "  -  " + LoginUser.getName() + "님");
        setSize(1100, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        try {
            // 흐름 [시작 12] 협업용 표 준비 → CollabSchema.prepare()로 이동
            CollabSchema.prepare(conn);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "협업 기능 표를 준비하지 못했습니다.\n메모장 · 아이디어 보드 · 문서 탭이 동작하지 않을 수 있습니다.\n" + e.getMessage(),
                    "DB 준비 오류", JOptionPane.WARNING_MESSAGE);
        }

        // 흐름 [시작 14] 탭 9개를 만들어 붙임. 화면 객체마다 생성자에서 DB를 처음 읽음
        JTabbedPane tabbedPane = new JTabbedPane();

        DashboardPanel dashboardPanel = new DashboardPanel(conn, teamId);
        tabbedPane.addTab("대시보드", dashboardPanel);

        TaskFrame taskFrame = null;
        try {
            taskFrame = new TaskFrame(conn, teamId);
            tabbedPane.addTab("업무 관리", taskFrame.getContentPane());
        } catch (Exception e) {
            e.printStackTrace();
        }
        final TaskFrame taskTab = taskFrame;

        KanbanPanel kanbanPanel = new KanbanPanel(conn, teamId);
        tabbedPane.addTab("칸반 보드", kanbanPanel);

        SchedulePanel schedulePanel = new SchedulePanel(conn, teamId);
        tabbedPane.addTab("일정", schedulePanel);

        try {
            MemberFrame memberFrame = new MemberFrame(conn, teamId);
            tabbedPane.addTab("팀원 관리", memberFrame.getContentPane());
        } catch (Exception e) {
            e.printStackTrace();
        }

        MaterialPanel materialPanel = new MaterialPanel(conn, teamId);
        tabbedPane.addTab("자료 관리", materialPanel);

        MemoPanel memoPanel = new MemoPanel(conn, teamId);
        tabbedPane.addTab("팀 메모장", memoPanel);

        BoardPanel boardPanel = new BoardPanel(conn, teamId);
        tabbedPane.addTab("아이디어 보드", boardPanel);

        PagePanel pagePanel = new PagePanel(conn, teamId);
        tabbedPane.addTab("문서", pagePanel);

        // 흐름 [시작 15] 이후 탭을 바꿀 때마다 stateChanged() → 그 화면의 reload() 실행
        tabbedPane.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                Component selected = tabbedPane.getSelectedComponent();

                if (selected == dashboardPanel) {
                    // 흐름 [대시보드 1] 대시보드 탭을 고르면 DashboardPanel.reload()로 이동
                    dashboardPanel.reload();
                } else if (taskTab != null && selected == taskTab.getContentPane()) {
                    taskTab.reload();
                } else if (selected == kanbanPanel) {
                    kanbanPanel.reload();
                } else if (selected == schedulePanel) {
                    schedulePanel.reload();
                } else if (selected == materialPanel) {
                    materialPanel.reload();
                } else if (selected == memoPanel) {
                    memoPanel.reload();
                } else if (selected == boardPanel) {
                    boardPanel.reload();
                } else if (selected == pagePanel) {
                    pagePanel.reload();
                }
            }
        });

        add(tabbedPane, BorderLayout.CENTER);
    }

    private int chooseTeam() {
        List<TeamDAO.TeamInfo> teams;
        try {
            // 흐름 [팀 선택 2] 내 팀 목록 읽기 → TeamDAO.findMyTeams()
            teams = TeamDAO.findMyTeams(conn, LoginUser.getUserId());
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "팀 정보를 읽지 못했습니다: " + e.getMessage());
            System.exit(0);
            return 0;
        }

        if (teams.isEmpty()) {
            JOptionPane.showMessageDialog(null,
                    "소속된 팀이 없습니다.\n팀장에게 팀원 등록을 요청하거나, 로그인 화면에서 새 팀을 만드세요.");
            System.exit(0);
            return 0;
        }

        TeamDAO.TeamInfo selected = teams.get(0);
        if (teams.size() > 1) {
            Object choice = JOptionPane.showInputDialog(null, "어느 팀을 열까요?", "팀 선택",
                    JOptionPane.QUESTION_MESSAGE, null, teams.toArray(), selected);
            if (choice != null) {
                selected = (TeamDAO.TeamInfo) choice;
            }
        }

        LoginUser.selectTeam(selected.getTeamId(), selected.getTeamName());
        return selected.getTeamId();
    }
}
