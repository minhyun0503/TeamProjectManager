package teamproject.common;

import java.awt.BorderLayout;
import java.awt.Component;
import java.sql.Connection;
import java.sql.SQLException;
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

// 로그인 후 열리는 통합 화면. 기능별 화면을 탭으로 모아 보여준다.
// JFrame(스윙): 제목 표시줄이 있는 창. 이 클래스는 JFrame을 상속받아 프로그램의 메인 창이 된다.
// JTabbedPane: 위쪽에 탭 버튼이 있고, 누른 탭의 화면만 보여 주는 부품
public class MainFrame extends JFrame {

    private Connection conn;
    private int teamId = LoginUser.TEAM_ID; // 현재는 1번 팀 고정

    public MainFrame(Connection conn) {
        this.conn = conn;

        setTitle("팀 프로젝트 통합 관리 시스템  -  " + LoginUser.getName() + "님");
        setSize(1100, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // 협업 기능(메모장 · 포스트잇 · 문서)용 표가 없으면 만든다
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

        // ── 프로젝트 현황 ──
        DashboardPanel dashboardPanel = new DashboardPanel(conn, teamId);
        tabbedPane.addTab("대시보드", dashboardPanel);

        // ── 업무 ──
        // TaskFrame · MemberFrame은 원래 따로 뜨는 창(JFrame)이라서,
        // getContentPane()으로 창 안쪽 내용만 꺼내 탭에 붙인다
        TaskFrame taskFrame = null;
        try {
            taskFrame = new TaskFrame(conn);
            tabbedPane.addTab("업무 관리", taskFrame.getContentPane());
        } catch (Exception e) {
            e.printStackTrace();
        }
        final TaskFrame taskTab = taskFrame; // 아래 탭 전환 코드에서 쓰려고 final 변수로 담아 둔다

        KanbanPanel kanbanPanel = new KanbanPanel(conn, teamId);
        tabbedPane.addTab("칸반 보드", kanbanPanel);

        SchedulePanel schedulePanel = new SchedulePanel(conn, teamId);
        tabbedPane.addTab("일정", schedulePanel);

        // ── 팀 · 자료 ──
        try {
            MemberFrame memberFrame = new MemberFrame(conn, teamId);
            tabbedPane.addTab("팀원 관리", memberFrame.getContentPane());
        } catch (Exception e) {
            e.printStackTrace();
        }

        MaterialPanel materialPanel = new MaterialPanel(conn, teamId);
        tabbedPane.addTab("자료 관리", materialPanel);

        // ── 협업 (실시간 메모장 · 패들렛 · 노션 스타일) ──
        MemoPanel memoPanel = new MemoPanel(conn, teamId);
        tabbedPane.addTab("팀 메모장", memoPanel);

        BoardPanel boardPanel = new BoardPanel(conn, teamId);
        tabbedPane.addTab("아이디어 보드", boardPanel);

        PagePanel pagePanel = new PagePanel(conn, teamId);
        tabbedPane.addTab("문서", pagePanel);

        // 탭을 바꿀 때마다 그 화면을 최신 내용으로 다시 읽는다
        // (탭 번호 대신 화면 객체로 비교해서, 탭 순서를 바꿔도 안전하다)
        // ChangeListener: 선택된 탭이 바뀌면 자바가 stateChanged()를 자동으로 호출한다 (익명 클래스로 구현)
        // 흐름 [시작 15] 이후 탭을 바꿀 때마다 stateChanged() → 그 화면의 reload() 실행
        tabbedPane.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                Component selected = tabbedPane.getSelectedComponent();

                if (selected == dashboardPanel) {
                    // 흐름 [대시보드 1] 대시보드 탭을 고르면 DashboardPanel.reload()로 이동
                    dashboardPanel.reload();
                } else if (taskTab != null && selected == taskTab.getContentPane()) {
                    // [새로고침 수정] 칸반 보드에서 상태를 바꾸고 와도 업무 표 · 진행률이 최신으로 보이게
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
}
