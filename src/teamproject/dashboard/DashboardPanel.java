package teamproject.dashboard; // 이 파일이 속한 패키지

import java.awt.BorderLayout; // BorderLayout: 위·아래·좌·우·가운데 배치
import java.awt.Font; // Font: 글꼴
import java.awt.GridLayout; // GridLayout: 격자(행·열) 배치
import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.PreparedStatement; // PreparedStatement: ?를 채워 SQL을 실행하는 객체
import java.sql.ResultSet; // ResultSet: SELECT 조회 결과
import java.time.LocalDate; // LocalDate: 날짜(년-월-일)
import java.util.List; // List: 목록 인터페이스
import javax.swing.BorderFactory; // BorderFactory: 테두리·여백 만들기
import javax.swing.JButton; // JButton: 버튼
import javax.swing.JLabel; // JLabel: 글자 표시
import javax.swing.JOptionPane; // JOptionPane: 팝업 창
import javax.swing.JPanel; // JPanel: 부품을 담는 판
import javax.swing.JProgressBar; // JProgressBar: 진행률 막대
import javax.swing.JScrollPane; // JScrollPane: 스크롤 영역
import javax.swing.JTable; // JTable: 표 화면
import javax.swing.SwingConstants; // SwingConstants: 글자 정렬 상수
import javax.swing.table.DefaultTableModel; // DefaultTableModel: 표 데이터
import teamproject.progress.InlineProgressDAO; // 진행률 담당 InlineProgressDAO 클래스를 쓰려고 가져옴
import teamproject.progress.InlineProgressData; // 진행률 담당 InlineProgressData 클래스를 쓰려고 가져옴
import teamproject.material.MaterialDAO; // 자료·대시보드 담당 MaterialDAO 클래스를 쓰려고 가져옴

public class DashboardPanel extends JPanel { // JPanel을 상속한 대시보드 화면

    private Connection conn; // DB 연결
    private int teamId; // 팀 번호

    private JProgressBar overallProgressBar; // 전체 진행률 막대
    private JLabel statusSummaryLabel; // 현황 요약 글자
    private DefaultTableModel taskSummaryModel; // 업무 요약 표 데이터
    private DefaultTableModel materialSummaryModel; // 자료 요약 표 데이터
    private JButton refreshButton; // 새로고침 버튼

    public DashboardPanel(Connection conn, int teamId) { // 대시보드 생성자
        this.conn = conn; // 받은 DB 연결를 필드에 저장
        this.teamId = teamId; // 받은 팀 번호를 필드에 저장

        setLayout(new BorderLayout(10, 10)); // 바깥 배치 (간격 10)
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10)); // 가장자리 여백 10

        JPanel topPanel = new JPanel(new BorderLayout()); // 위쪽 패널
        JLabel titleLabel = new JLabel("프로젝트 종합 대시보드 (팀 " + teamId + ")", SwingConstants.LEFT); // 제목 글자 (왼쪽 정렬)
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 18)); // 글꼴: 맑은 고딕, 굵게, 18
        refreshButton = new JButton("새로고침"); // 새로고침 버튼
        // e -> reload() 는 람다식: "이벤트 e가 오면 reload()를 실행"하는 ActionListener를 짧게 쓴 문법
        refreshButton.addActionListener(e -> reload()); // 누르면 reload() (람다식)

        topPanel.add(titleLabel, BorderLayout.WEST); // titleLabel를 왼쪽에 붙임
        topPanel.add(refreshButton, BorderLayout.EAST); // refreshButton를 오른쪽에 붙임
        add(topPanel, BorderLayout.NORTH); // topPanel를 위쪽에 붙임

        JPanel centerPanel = new JPanel(new BorderLayout(10, 10)); // 가운데 패널

        JPanel progressCard = new JPanel(new GridLayout(2, 1, 5, 5)); // 진행 현황 상자 (2줄)
        progressCard.setBorder(BorderFactory.createTitledBorder("전체 프로젝트 진행 현황")); // 제목이 있는 테두리

        overallProgressBar = new JProgressBar(0, 100); // 전체 진행률 막대 (0~100)
        overallProgressBar.setStringPainted(true); // 막대 위에 글자 표시
        overallProgressBar.setFont(new Font("맑은 고딕", Font.BOLD, 14)); // 막대 글꼴

        statusSummaryLabel = new JLabel("현황 정보를 계산 중입니다...", SwingConstants.CENTER); // 요약 글자 (가운데 정렬)
        statusSummaryLabel.setFont(new Font("맑은 고딕", Font.PLAIN, 13)); // 요약 글꼴

        progressCard.add(overallProgressBar); // 막대 추가
        progressCard.add(statusSummaryLabel); // 요약 글자 추가
        centerPanel.add(progressCard, BorderLayout.NORTH); // progressCard를 위쪽에 붙임

        JPanel tablesPanel = new JPanel(new GridLayout(1, 2, 10, 10)); // 표 2개를 가로로 놓는 패널

        String[] taskCols = {"업무명", "담당자", "마감일", "상태"}; // 업무 표 열 이름
        taskSummaryModel = new DefaultTableModel(taskCols, 0) { // 업무 표 데이터 (익명 클래스로 수정 막기)
            @Override
            public boolean isCellEditable(int row, int col) { return false; } // 항상 수정 불가
        };
        JTable taskTable = new JTable(taskSummaryModel); // 업무 표 화면
        JPanel taskPanel = new JPanel(new BorderLayout()); // 업무 표 상자
        taskPanel.setBorder(BorderFactory.createTitledBorder("주요 / 마감 임박 업무 목록")); // 제목이 있는 테두리
        taskPanel.add(new JScrollPane(taskTable), BorderLayout.CENTER); // 표를 스크롤 영역에 넣어 가운데에

        String[] matCols = {"자료명", "URL 링크", "등록일"}; // 자료 표 열 이름
        materialSummaryModel = new DefaultTableModel(matCols, 0) { // 자료 표 데이터 (익명 클래스로 수정 막기)
            @Override
            public boolean isCellEditable(int row, int col) { return false; } // 항상 수정 불가
        };
        JTable matTable = new JTable(materialSummaryModel); // 자료 표 화면
        JPanel matPanel = new JPanel(new BorderLayout()); // 자료 표 상자
        matPanel.setBorder(BorderFactory.createTitledBorder("최근 공유 자료 목록")); // 제목이 있는 테두리
        matPanel.add(new JScrollPane(matTable), BorderLayout.CENTER); // 표를 스크롤 영역에 넣어 가운데에

        tablesPanel.add(taskPanel); // taskPanel를 tablesPanel에 추가
        tablesPanel.add(matPanel); // matPanel를 tablesPanel에 추가

        centerPanel.add(tablesPanel, BorderLayout.CENTER); // tablesPanel를 가운데에 붙임
        add(centerPanel, BorderLayout.CENTER); // centerPanel를 가운데에 붙임

        reload(); // 처음 화면 채우기
    }

    public void reload() { // 대시보드를 다시 계산하는 메서드
        try { // 오류가 날 수 있는 코드 시작
            // 1. 진행률 및 마감/지연 업무 계산 (InlineProgressDAO 활용)
            // 흐름 [대시보드 2] 진행률 데이터 → InlineProgressDAO.load(), getPercent(0)
            InlineProgressData progressData = InlineProgressDAO.load(conn, teamId); // [진행률 담당] InlineProgressDAO.load(): 팀원·업무 읽기
            int percent = progressData.getPercent(0); // [진행률 담당] InlineProgressData.getPercent(0): 팀 전체 진행률
            int completed = progressData.getCompletedCount(0); // [진행률 담당] 완료 개수
            int total = progressData.getTotalCount(0); // [진행률 담당] 전체 개수

            overallProgressBar.setValue(percent); // 막대 길이
            overallProgressBar.setString(percent + "% (" + completed + " / " + total + " 개 완료)"); // 막대 글자

            int todayCount = 0; // 오늘 마감 개수
            int lateCount = 0; // 지연 개수
            LocalDate today = LocalDate.now(); // 오늘 날짜

            for (InlineProgressData.Task t : progressData.getTasks()) { // 업무를 하나씩 (향상된 for문)
                if (!"완료".equals(t.getStatus()) && t.getDueDate() != null) { // 완료가 아니고 마감일이 있으면
                    if (t.getDueDate().equals(today)) { // 마감일이 오늘이면
                        todayCount++; // 오늘 마감 +1
                    } else if (t.getDueDate().isBefore(today)) { // 지났으면
                        lateCount++; // 지연 +1
                    }
                }
            }

            // String.format: %d 자리에 뒤의 숫자를 순서대로 넣어 글자를 만든다
            statusSummaryLabel.setText(String.format("총 업무: %d개  |  완료: %d개  |  오늘 마감: %d개  |  지연 업무: %d개", // 요약 글자 만들기 (%d 자리에 숫자)
                    total, completed, todayCount, lateCount)); // 넣을 숫자 4개

            // 2. 대시보드 업무 표 데이터 직접 조회 (오류 방지 안전 처리)
            // 흐름 [대시보드 3] 업무 표는 SQL을 직접 실행해 채움
            taskSummaryModel.setRowCount(0); // 표의 기존 줄을 모두 지움
            // """ ... """ : 텍스트 블록(여러 줄 문자열), 아래 try ( ) 는 try-with-resources(블록이 끝나면 자동 close)
            String taskSql = """
                    SELECT t.title, COALESCE(u.name, '담당자 없음') AS name, t.due_date, t.status
                    FROM tasks t
                    LEFT JOIN users u ON t.assignee_id = u.user_id
                    WHERE t.team_id = ?
                    ORDER BY t.due_date ASC, t.task_id DESC
                    """; // SQL 끝
            try (PreparedStatement pstmt = conn.prepareStatement(taskSql)) { // SQL 준비 (자동으로 닫힘)
                pstmt.setInt(1, teamId); // 1번째 ?에 팀 번호 넣기
                try (ResultSet rs = pstmt.executeQuery()) { // SELECT 실행 (자동으로 닫힘)
                    while (rs.next()) { // 결과를 한 줄씩 읽음
                        String title = rs.getString("title"); // 업무명
                        String name = rs.getString("name"); // 담당자 이름
                        java.sql.Date dueDate = rs.getDate("due_date"); // 마감일
                        String status = rs.getString("status"); // 상태

                        taskSummaryModel.addRow(new Object[]{ // 표에 한 줄 추가
                            title != null ? title : "", // 업무명 (null이면 빈 글자)
                            name != null ? name : "", // 담당자 (null이면 빈 글자)
                            dueDate != null ? dueDate.toString() : "마감일 없음", // 마감일 (없으면 '마감일 없음')
                            status != null ? status : "" // 상태 (null이면 빈 글자)
                        });
                    }
                }
            }

            // 3. 최근 자료 목록 세팅 (MaterialDAO 활용)
            materialSummaryModel.setRowCount(0); // 표의 기존 줄을 모두 지움
            // 흐름 [대시보드 4] 최근 자료 5개 → MaterialDAO.getRecentMaterials()
            List<MaterialDAO.MaterialInfo> materials = MaterialDAO.getRecentMaterials(conn, teamId, 5); // 최근 자료 5개 읽기
            for (MaterialDAO.MaterialInfo m : materials) { // 자료를 하나씩
                materialSummaryModel.addRow(new Object[]{m.getTitle(), m.getUrl(), m.getCreatedAt()}); // 표에 한 줄 추가
            }

        } catch (Exception e) { // 모든 종류의 오류를 여기서 처리
            JOptionPane.showMessageDialog(this, "대시보드 새로고침 실패: " + e.getMessage()); // 실패 안내
        }
    }
}