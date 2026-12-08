package teamproject.progress; // 이 파일이 속한 패키지

import java.awt.BorderLayout; // BorderLayout: 위·아래·좌·우·가운데 배치
import java.awt.GridLayout; // GridLayout: 격자(행·열) 배치
import java.awt.event.ActionEvent; // ActionEvent: 버튼 클릭 이벤트
import java.awt.event.ActionListener; // ActionListener: 버튼 클릭을 감지하는 인터페이스
import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.time.LocalDate; // LocalDate: 날짜(년-월-일)
import java.time.format.DateTimeParseException; // DateTimeParseException: 날짜 형식 오류
import javax.swing.BorderFactory; // BorderFactory: 테두리·여백 만들기
import javax.swing.JButton; // JButton: 버튼
import javax.swing.JComboBox; // JComboBox: 선택 상자
import javax.swing.JFrame; // JFrame: 창
import javax.swing.JLabel; // JLabel: 글자 표시
import javax.swing.JPanel; // JPanel: 부품을 담는 판
import javax.swing.JProgressBar; // JProgressBar: 진행률 막대
import javax.swing.JOptionPane; // JOptionPane: 팝업 창
import javax.swing.table.DefaultTableModel; // DefaultTableModel: 표 데이터
import teamproject.task.TaskDAO; // 업무 관리 담당 TaskDAO 클래스를 쓰려고 가져옴

// [이*주 담당 3] 계산한 값을 기존 업무 화면에 보여줍니다.
// ActionListener: 버튼 클릭과 이름 선택을 처리합니다.
// 업무 변경 후에는 새로고침 버튼을 눌러 진행률과 마감 안내를 갱신합니다.
public class InlineProgressPanel extends JPanel // JPanel을 상속한 진행률 패널
        implements ActionListener { // ActionListener를 직접 구현 (버튼·선택 상자 이벤트 처리)

    private Connection conn; // DB 연결
    private int teamId; // 팀 번호
    private DefaultTableModel taskModel; // 업무 표 데이터 (업무 화면 것을 같이 씀)
    private InlineProgressData data; // 계산용 데이터
    private JComboBox<InlineProgressData.Person> personBox; // JComboBox(스윙): 펼쳐서 하나를 고르는 선택 상자
    private JProgressBar teamBar;   // JProgressBar(스윙): 0~100 값을 막대로 보여 주는 진행률 막대
    private JProgressBar personBar; // 개인 진행률 막대
    private JButton refreshButton; // 새로고침 버튼
    private JLabel notice; // 안내 글자
    private int deadlineColumn; // '마감 안내' 열 번호
    // 이름 목록을 채우는 동안 이름 선택 이벤트가 실행되지 않게 하는 표시입니다.
    private boolean updating = false; // 선택 상자를 채우는 중인지 표시

    // 팀원 TaskFrame 생성자의 첫 TaskDAO.loadTasks(conn, tableModel); 바로 아래에
    // InlineProgressPanel.attach(this, conn, tableModel, teamId); 를 한 번 추가합니다.
    // 아래 메서드는 기존 업무 화면 위에 내 패널을 붙이는 역할입니다.
    // [새로고침 수정] 붙인 패널을 돌려줘서 업무 화면이 등록 · 수정 후 진행률도 같이 갱신할 수 있게 한다.
    public static InlineProgressPanel attach(JFrame frame, Connection conn, // 업무 화면 위에 패널을 붙이는 메서드
            DefaultTableModel taskModel, int teamId) { // 업무 표 데이터와 팀 번호
        InlineProgressPanel panel = new InlineProgressPanel(conn, taskModel, teamId); // 패널 객체 생성
        frame.add(panel, BorderLayout.NORTH); // panel를 위쪽에 붙임
        frame.revalidate(); // 부품을 다시 배치
        return panel; // 만든 패널을 돌려줌 (새로고침 수정)
    }

    public InlineProgressPanel(Connection conn, DefaultTableModel taskModel, int teamId) { // 진행률 패널 생성자
        this.conn = conn; // 받은 DB 연결를 필드에 저장
        this.taskModel = taskModel; // 받은 taskModel를 필드에 저장
        this.teamId = teamId; // 받은 팀 번호를 필드에 저장
        setLayout(new BorderLayout(8, 4)); // 바깥 배치 (가로 간격 8, 세로 4)
        setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8)); // 가장자리 여백

        // 1. 화면 부품을 만듭니다. 진행률 막대의 범위는 0~100입니다.
        personBox = new JComboBox<InlineProgressData.Person>(); // 개인 선택 상자
        teamBar = new JProgressBar(0, 100); // 팀 진행률 막대 (0~100)
        personBar = new JProgressBar(0, 100); // 개인 진행률 막대 (0~100)
        teamBar.setStringPainted(true); // 막대 위에 글자 표시
        personBar.setStringPainted(true); // 막대 위에 글자 표시
        refreshButton = new JButton("새로고침"); // 새로고침 버튼
        notice = new JLabel(" "); // 안내 글자 (처음엔 빈칸)

        // 2. 왼쪽은 이름, 가운데는 막대, 오른쪽은 버튼입니다.
        JPanel labels = new JPanel(new GridLayout(2, 1, 0, 4)); // 왼쪽: 2줄 패널
        labels.add(new JLabel(teamId + "번 팀 전체 진행률")); // 1줄: 팀 진행률 글자
        JPanel personal = new JPanel(new BorderLayout(4, 0)); // 2줄: 개인 선택 줄
        personal.add(new JLabel("개인"), BorderLayout.WEST); // 왼쪽에 '개인' 글자
        personal.add(personBox, BorderLayout.CENTER); // personBox를 가운데에 붙임
        labels.add(personal); // personal를 labels에 추가
        JPanel bars = new JPanel(new GridLayout(2, 1, 0, 4)); // 가운데: 막대 2줄 패널
        bars.add(teamBar); // teamBar를 bars에 추가
        bars.add(personBar); // personBar를 bars에 추가
        add(labels, BorderLayout.WEST); // labels를 왼쪽에 붙임
        add(bars, BorderLayout.CENTER); // bars를 가운데에 붙임
        add(refreshButton, BorderLayout.EAST); // refreshButton를 오른쪽에 붙임
        add(notice, BorderLayout.SOUTH); // notice를 아래쪽에 붙임

        // 기존 업무 표의 마지막에 마감 안내 열을 하나 추가합니다.
        deadlineColumn = taskModel.getColumnCount(); // 추가할 열의 번호 (지금 열 개수)
        taskModel.addColumn("마감 안내"); // 업무 표에 '마감 안내' 열 추가
        personBox.addActionListener(this); // 선택 상자 이벤트를 이 객체가 받음
        refreshButton.addActionListener(this); // 버튼 이벤트를 이 객체가 받음
        reload(); // 처음 계산
    }

    // 이름을 선택하거나 새로고침 버튼을 눌렀을 때 실행합니다.
    @Override
    public void actionPerformed(ActionEvent event) { // 선택 상자·버튼을 누르면 자동 호출
        if (updating) { // 선택 상자를 채우는 중이면
            return; // 이름 목록을 채우는 중에는 계산하지 않습니다.
        }
        if (event.getSource() == personBox) { // 선택 상자에서 온 이벤트면
            showProgress(); // 진행률 다시 그리기
        } else if (event.getSource() == refreshButton) { // 새로고침 버튼이면
            refresh(); // 다시 읽기
        }
    }

    // 업무 표를 DB에서 다시 채운 다음 진행률과 마감 안내도 다시 계산합니다.
    // 새로고침 버튼, 업무 등록 · 수정 · 삭제 후, 업무 관리 탭을 열 때 호출됩니다.
    public void refresh() { // 업무 표와 진행률을 새로 읽는 메서드 (새로고침 수정)
        try { // 오류가 날 수 있는 코드 시작
            // 기존 업무 조회 함수를 그대로 사용합니다.
            // 흐름 [업무 9] 업무 표를 DB에서 다시 채우고 → reload()로 진행률 계산
            TaskDAO.loadTasks(conn, taskModel, teamId); // TaskDAO.loadTasks(): 업무 표 다시 채우기 [DB·공통 담당 수정: 팀 번호 전달]
            reload(); // 진행률 다시 계산
        } catch (SQLException ex) { // DB 오류가 나면 여기로 옴
            notice.setText("조회 실패 · 기존 값은 최신이 아닐 수 있음"); // 실패 안내 글자
            JOptionPane.showMessageDialog(this, ex.getMessage()); // 오류 팝업
        }
    }

    // DB에서 최신 업무를 읽고, 이름 목록과 진행률을 다시 표시합니다.
    private void reload() { // 진행률 데이터를 다시 읽는 메서드
        updating = true; // 채우는 중 표시 (이벤트 무시)
        try { // 오류가 날 수 있는 코드 시작
            int selectedId = -1; // 고르고 있던 사람 번호 (없으면 -1)
            InlineProgressData.Person selected; // 고른 사람 변수
            selected = (InlineProgressData.Person) personBox.getSelectedItem(); // 선택 상자에서 고른 사람
            if (selected != null) { // 고른 사람이 있으면
                selectedId = selected.getUserId(); // 번호 기억
            }
            // 흐름 [업무 10] 팀원·업무를 DB에서 읽음 → InlineProgressDAO.load()로 이동
            data = InlineProgressDAO.load(conn, teamId); // DB에서 팀원·업무 읽기
            personBox.removeAllItems(); // 선택 상자 비우기
            for (int i = 0; i < data.getPeople().size(); i++) { // 사람을 하나씩
                InlineProgressData.Person person = data.getPeople().get(i); // 사람 꺼내기
                personBox.addItem(person); // 선택 상자에 추가
                if (person.getUserId() == selectedId) { // 고르고 있던 사람이면
                    personBox.setSelectedItem(person); // 다시 선택
                }
            }
            // 흐름 [업무 12] 마감 안내 열을 채우고, 다음 줄 showProgress()로 막대를 그림
            showDeadlines(); // 마감 안내 열 채우기
            showProgress(); // 막대 그리기
        } catch (SQLException ex) { // DB 오류가 나면 여기로 옴
            notice.setText("진행률 조회 실패 · 새로고침 필요"); // 실패 안내 글자
            JOptionPane.showMessageDialog(this, ex.getMessage()); // 오류 팝업
        } finally { // 오류가 나도 반드시 실행되는 부분
            updating = false; // 오류가 나더라도 갱신 중 표시를 해제합니다.
        }
    }

    private void showProgress() { // 막대와 안내 글자를 그리는 메서드
        if (data == null) { // 데이터가 없으면
            return; // 끝냄
        }
        setBar(teamBar, 0); // 0은 팀 전체를 뜻합니다.
        int userId = -1; // 고른 사람 번호 (없으면 -1)
        InlineProgressData.Person selected; // 고른 사람 변수
        selected = (InlineProgressData.Person) personBox.getSelectedItem(); // 선택 상자에서 고른 사람
        if (selected != null) { // 있으면
            userId = selected.getUserId(); // 번호
        }
        setBar(personBar, userId); // 개인 막대 그리기

        int todayCount = 0; // 오늘 마감 개수
        int lateCount = 0; // 지연 개수
        LocalDate today = LocalDate.now(); // 오늘 날짜
        for (int i = 0; i < data.getTasks().size(); i++) { // 업무를 하나씩
            InlineProgressData.Task task = data.getTasks().get(i); // 업무 꺼내기
            if (!"완료".equals(task.getStatus()) && task.getDueDate() != null) { // 완료가 아니고 마감일이 있으면
                if (task.getDueDate().equals(today)) { // 마감일이 오늘이면
                    todayCount++; // 오늘 마감 +1
                } else if (task.getDueDate().isBefore(today)) { // 마감일이 지났으면
                    lateCount++; // 지연 +1
                }
            }
        }
        notice.setText(teamId + "번 팀 · 오늘 마감 " + todayCount + "개 / 지연 " // 안내 글자 표시
                + lateCount + "개   |   업무 변경 후 새로고침을 눌러 주세요"); // 지연 개수와 안내
    }

    private void setBar(JProgressBar bar, int userId) { // 막대 하나를 그리는 메서드
        int total = data.getTotalCount(userId); // 전체 개수
        int completed = data.getCompletedCount(userId); // 완료 개수
        int percent = data.getPercent(userId); // 진행률 %
        bar.setValue(percent); // 막대 길이
        if (total == 0) { // 업무가 없으면
            bar.setString("0% (업무 없음)"); // 막대 글자
        } else {
            bar.setString(percent + "% (" + completed + "/" + total + "개 완료)"); // 막대 글자: 50% (2/4개 완료)
        }
    }

    private void showDeadlines() { // 마감 안내 열을 채우는 메서드
        // 원래 표 순서: 0 번호, 1 업무명, 2 담당자, 3 마감일, 4 상태.
        for (int row = 0; row < taskModel.getRowCount(); row++) { // 업무 표의 줄을 하나씩
            Object dateValue = taskModel.getValueAt(row, 3); // 3번 칸: 마감일
            String status = String.valueOf(taskModel.getValueAt(row, 4)); // 4번 칸: 상태
            LocalDate dueDate = null; // 마감일 변수
            String message; // 안내 글자 변수
            try { // 오류가 날 수 있는 코드 시작
                if (dateValue != null) { // 마감일이 있으면
                    dueDate = LocalDate.parse(dateValue.toString()); // 글자를 날짜로 바꿈
                }
                message = InlineProgressData.getDeadline(status, dueDate, LocalDate.now()); // 안내 글자 만들기
            } catch (DateTimeParseException ex) { // 날짜 형식이 틀리면 여기로 옴
                message = "날짜 확인 필요"; // 날짜가 이상할 때 글자
            }
            taskModel.setValueAt(message, row, deadlineColumn); // '마감 안내' 칸에 쓰기
        }
    }
}
