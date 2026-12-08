package teamproject.common;//이 파일이 속한 패키지

import java.awt.BorderLayout;//BorderLayout: 위·아래·좌·우·가운데 배치
import java.awt.Component;//Component: 화면 부품의 공통 부모 클래스
import java.sql.Connection;//Connection: DB 연결 객체
import java.sql.SQLException;//SQLException: DB 관련 오류
import java.util.List;//List: 목록 인터페이스
import javax.swing.JFrame;//JFrame: 창
import javax.swing.JOptionPane;//JOptionPane: 팝업 창
import javax.swing.JTabbedPane;//JTabbedPane: 탭 화면
import javax.swing.event.ChangeEvent;//ChangeEvent: 탭 바뀜 이벤트
import javax.swing.event.ChangeListener;//ChangeListener: 탭 바뀜을 감지하는 인터페이스
import teamproject.collab.BoardPanel;//DB·공통 담당(협업) BoardPanel 클래스를 쓰려고 가져옴
import teamproject.dashboard.DashboardPanel;//자료·대시보드 담당 DashboardPanel 클래스를 쓰려고 가져옴
import teamproject.collab.KanbanPanel;//DB·공통 담당(협업) KanbanPanel 클래스를 쓰려고 가져옴
import teamproject.material.MaterialPanel;//자료·대시보드 담당 MaterialPanel 클래스를 쓰려고 가져옴
import teamproject.member.MemberFrame;//로그인·팀원 관리 담당 MemberFrame 클래스를 쓰려고 가져옴
import teamproject.collab.MemoPanel;//DB·공통 담당(협업) MemoPanel 클래스를 쓰려고 가져옴
import teamproject.collab.PagePanel;//DB·공통 담당(협업) PagePanel 클래스를 쓰려고 가져옴
import teamproject.collab.SchedulePanel;//DB·공통 담당(협업) SchedulePanel 클래스를 쓰려고 가져옴
import teamproject.task.TaskFrame;//업무 관리 담당 TaskFrame 클래스를 쓰려고 가져옴

public class MainFrame extends JFrame {//JFrame을 상속한 메인 창

    private Connection conn;//DB 연결
    private int teamId;//지금 보고 있는 팀 번호 (chooseTeam()으로 정함)

    public MainFrame(Connection conn) {//통합 화면 생성자
        this.conn = conn;//받은 DB 연결를 필드에 저장

        // 흐름 [팀 선택 1] 로그인한 사람이 속한 팀 중에서 볼 팀을 정함 → chooseTeam()
        this.teamId = chooseTeam();//팀 번호 정하기 (팀이 없으면 프로그램 종료)

        setTitle("팀 프로젝트 통합 관리 시스템  -  " + LoginUser.getTeamName()//창 제목 (팀 이름 포함)
                + "  -  " + LoginUser.getName() + "님");//로그인한 이름
        setSize(1100, 700);//창 크기 1100x700
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);//X를 누르면 프로그램 종료
        setLocationRelativeTo(null);//창을 화면 가운데에 배치

        try {//오류가 날 수 있는 코드 시작
            // 흐름 [시작 12] 협업용 표 준비 → CollabSchema.prepare()로 이동
            CollabSchema.prepare(conn);//협업 표 3개 준비
        } catch (SQLException e) {//DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this,//실패하면 경고 팝업
                    "협업 기능 표를 준비하지 못했습니다.\n메모장 · 아이디어 보드 · 문서 탭이 동작하지 않을 수 있습니다.\n" + e.getMessage(),//경고 내용
                    "DB 준비 오류", JOptionPane.WARNING_MESSAGE);//제목과 경고 아이콘
        }

        // 흐름 [시작 14] 탭 9개를 만들어 붙임. 화면 객체마다 생성자에서 DB를 처음 읽음
        JTabbedPane tabbedPane = new JTabbedPane();//탭 부품 생성

        DashboardPanel dashboardPanel = new DashboardPanel(conn, teamId);//[자료·대시보드 담당] DashboardPanel 화면 생성
        tabbedPane.addTab("대시보드", dashboardPanel);//대시보드 탭 추가

        TaskFrame taskFrame = null;//업무 화면 변수 (실패하면 null로 남음)
        try {//오류가 날 수 있는 코드 시작
            taskFrame = new TaskFrame(conn, teamId);//[업무 관리 담당] TaskFrame 화면 생성 (팀 번호 전달)
            tabbedPane.addTab("업무 관리", taskFrame.getContentPane());//창 안쪽 내용만 꺼내 탭으로 추가
        } catch (Exception e) {//모든 종류의 오류를 여기서 처리
            e.printStackTrace();//오류 내용을 콘솔에 출력 (이 탭만 빠짐)
        }
        final TaskFrame taskTab = taskFrame;//아래 탭 전환 코드에서 쓰려고 final 변수로 담아 둔다

        KanbanPanel kanbanPanel = new KanbanPanel(conn, teamId);//칸반 보드 화면 생성
        tabbedPane.addTab("칸반 보드", kanbanPanel);//칸반 보드 탭 추가

        SchedulePanel schedulePanel = new SchedulePanel(conn, teamId);//일정 화면 생성
        tabbedPane.addTab("일정", schedulePanel);//일정 탭 추가

        try {//오류가 날 수 있는 코드 시작
            MemberFrame memberFrame = new MemberFrame(conn, teamId);//[로그인·팀원 관리 담당] MemberFrame 화면 생성
            tabbedPane.addTab("팀원 관리", memberFrame.getContentPane());//창 안쪽 내용만 꺼내 탭으로 추가
        } catch (Exception e) {//모든 종류의 오류를 여기서 처리
            e.printStackTrace();//오류 내용을 콘솔에 출력 (이 탭만 빠짐)
        }

        MaterialPanel materialPanel = new MaterialPanel(conn, teamId);//[자료·대시보드 담당] MaterialPanel 화면 생성
        tabbedPane.addTab("자료 관리", materialPanel);//자료 관리 탭 추가

        MemoPanel memoPanel = new MemoPanel(conn, teamId);//팀 메모장 화면 생성
        tabbedPane.addTab("팀 메모장", memoPanel);//팀 메모장 탭 추가

        BoardPanel boardPanel = new BoardPanel(conn, teamId);//아이디어 보드 화면 생성
        tabbedPane.addTab("아이디어 보드", boardPanel);//아이디어 보드 탭 추가

        PagePanel pagePanel = new PagePanel(conn, teamId);//문서 화면 생성
        tabbedPane.addTab("문서", pagePanel);//문서 탭 추가

        // 흐름 [시작 15] 이후 탭을 바꿀 때마다 stateChanged() → 그 화면의 reload() 실행
        tabbedPane.addChangeListener(new ChangeListener() {//탭이 바뀔 때 실행할 리스너 등록 (익명 클래스)
            @Override//부모 클래스(인터페이스)의 메서드를 다시 정의
            public void stateChanged(ChangeEvent e) {//탭이 바뀌면 자동으로 호출됨
                Component selected = tabbedPane.getSelectedComponent();//지금 선택된 탭의 화면 객체

                if (selected == dashboardPanel) {//대시보드 탭이면
                    // 흐름 [대시보드 1] 대시보드 탭을 고르면 DashboardPanel.reload()로 이동
                    dashboardPanel.reload();//[자료·대시보드 담당] DashboardPanel.reload() 호출
                } else if (taskTab != null && selected == taskTab.getContentPane()) {//업무 관리 탭이면
                    taskTab.reload();//업무 표·진행률 새로 읽기 (TaskFrame.reload)
                } else if (selected == kanbanPanel) {//칸반 탭이면
                    kanbanPanel.reload();//카드 새로 읽기
                } else if (selected == schedulePanel) {//일정 탭이면
                    schedulePanel.reload();//일정 새로 읽기
                } else if (selected == materialPanel) {//자료 관리 탭이면
                    materialPanel.reload();//[자료·대시보드 담당] MaterialPanel.reload() 호출
                } else if (selected == memoPanel) {//메모장 탭이면
                    memoPanel.reload();//메모 새로 읽기
                } else if (selected == boardPanel) {//아이디어 보드 탭이면
                    boardPanel.reload();//포스트잇 새로 읽기
                } else if (selected == pagePanel) {//문서 탭이면
                    pagePanel.reload();//페이지 목록 새로 읽기
                }
            }
        });

        add(tabbedPane, BorderLayout.CENTER);//tabbedPane를 가운데에 붙임
    }

    private int chooseTeam() {//팀 번호를 정하는 메서드
        List<TeamDAO.TeamInfo> teams;//내 팀 목록
        try {//오류가 날 수 있는 코드 시작
            // 흐름 [팀 선택 2] 내 팀 목록 읽기 → TeamDAO.findMyTeams()
            teams = TeamDAO.findMyTeams(conn, LoginUser.getUserId());//DB에서 읽기
        } catch (SQLException e) {//DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(null, "팀 정보를 읽지 못했습니다: " + e.getMessage());//실패 안내
            System.exit(0);//팀을 모르면 화면을 열 수 없으므로 종료
            return 0;//(실행되지 않지만 컴파일을 위해 필요)
        }

        if (teams.isEmpty()) {//속한 팀이 없으면
            JOptionPane.showMessageDialog(null,//안내 팝업
                    "소속된 팀이 없습니다.\n팀장에게 팀원 등록을 요청하거나, 로그인 화면에서 새 팀을 만드세요.");//안내 글자
            System.exit(0);//프로그램 종료
            return 0;//(실행되지 않지만 컴파일을 위해 필요)
        }

        TeamDAO.TeamInfo selected = teams.get(0);//기본값: 첫 번째 팀
        if (teams.size() > 1) {//팀이 여러 개면 고르게 한다
            Object choice = JOptionPane.showInputDialog(null, "어느 팀을 열까요?", "팀 선택",//선택창 띄우기
                    JOptionPane.QUESTION_MESSAGE, null, teams.toArray(), selected);//목록 = 내 팀들
            if (choice != null) {//골랐으면
                selected = (TeamDAO.TeamInfo) choice;//Object → TeamInfo로 형변환
            }
        }

        LoginUser.selectTeam(selected.getTeamId(), selected.getTeamName());//고른 팀을 저장
        return selected.getTeamId();//팀 번호 반환
    }
}
