package teamproject.collab; // 이 파일이 속한 패키지

import java.awt.BorderLayout; // BorderLayout: 위·아래·좌·우·가운데 배치
import java.awt.Color; // Color: 색
import java.awt.FlowLayout; // FlowLayout: 한 줄로 차례대로 배치
import java.awt.Font; // Font: 글꼴
import java.awt.GridLayout; // GridLayout: 격자(행·열) 배치
import java.awt.event.ActionEvent; // ActionEvent: 버튼 클릭 이벤트
import java.awt.event.ActionListener; // ActionListener: 버튼 클릭을 감지하는 인터페이스
import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.util.ArrayList; // ArrayList: 크기가 늘어나는 목록
import java.util.List; // List: 목록 인터페이스

import javax.swing.BorderFactory; // BorderFactory: 테두리·여백 만들기
import javax.swing.DefaultListModel; // DefaultListModel: 목록 데이터
import javax.swing.JButton; // JButton: 버튼
import javax.swing.JLabel; // JLabel: 글자 표시
import javax.swing.JList; // JList: 목록 화면
import javax.swing.JOptionPane; // JOptionPane: 팝업 창
import javax.swing.JPanel; // JPanel: 부품을 담는 판
import javax.swing.JScrollPane; // JScrollPane: 스크롤 영역
import javax.swing.ListSelectionModel; // ListSelectionModel: 목록 선택 방식 상수
import javax.swing.event.ListSelectionEvent; // ListSelectionEvent: 목록 선택 이벤트
import javax.swing.event.ListSelectionListener; // ListSelectionListener: 목록 선택을 감지하는 인터페이스
import teamproject.task.TaskDAO; // 업무 관리 담당 TaskDAO 클래스를 쓰려고 가져옴

// 칸반 보드 화면 (노션 · 트렐로의 보드 보기처럼 업무를 상태별 세 칸으로 나눠 보여줌)
// - 칸: 할 일 → 진행 중 → 완료
// - 카드를 고르고 [다음 단계 →] 를 누르면 오른쪽 칸으로 옮겨진다 (DB 상태도 바뀜)
// - 업무 등록 · 수정은 "업무 관리" 탭에서 한다.
// JPanel(스윙): 화면 부품을 담는 판. 이 클래스는 JPanel을 상속받아 MainFrame의 탭 하나가 된다.
public class KanbanPanel extends JPanel { // JPanel을 상속한 칸반 보드 화면

    private final Connection conn; // DB 연결
    private final int teamId; // 팀 번호

    // 세 칸의 목록. 0번 칸 = 할 일, 1번 칸 = 진행 중, 2번 칸 = 완료 (TaskDAO.STATUS_LIST 순서)
    private final List<DefaultListModel<KanbanDAO.Card>> models = new ArrayList<>(); // 칸별 데이터
    private final List<JList<KanbanDAO.Card>> lists = new ArrayList<>();             // 칸별 목록 화면
    private final JLabel[] countLabels = new JLabel[3];                              // 칸 제목

    public KanbanPanel(Connection conn, int teamId) { // 칸반 보드 생성자
        this.conn = conn; // 받은 DB 연결를 필드에 저장
        this.teamId = teamId; // 받은 팀 번호를 필드에 저장

        setLayout(new BorderLayout(5, 5)); // 바깥 배치: 위·가운데·아래 (간격 5)
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10)); // 가장자리 여백 10

        JLabel titleLabel = new JLabel("칸반 보드  ·  업무를 상태별로 한눈에 보고 단계를 옮깁니다"); // 위쪽 제목 글자
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 15)); // 글꼴: 맑은 고딕, 굵게, 15
        add(titleLabel, BorderLayout.NORTH); // titleLabel를 위쪽에 붙임

        // 칸 3개를 가로로 나란히 (1줄 3칸)
        JPanel columnsPanel = new JPanel(new GridLayout(1, 3, 10, 10)); // 1줄 3칸 격자 (칸 3개를 가로로)
        Color[] headerColors = { // 칸 제목 배경색 3개
                new Color(255, 224, 178),  // 할 일: 주황빛
                new Color(187, 222, 251),  // 진행 중: 파랑빛
                new Color(200, 230, 201)   // 완료: 초록빛
        };

        for (int i = 0; i < 3; i++) { // 칸 3개를 반복해서 만듦
            DefaultListModel<KanbanDAO.Card> model = new DefaultListModel<>(); // 이 칸의 카드 데이터
            JList<KanbanDAO.Card> list = new JList<>(model); // 데이터를 보여 주는 목록 화면
            list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); // 카드는 한 번에 하나만 선택
            list.setFont(new Font("맑은 고딕", Font.PLAIN, 13)); // 목록 글꼴
            list.setFixedCellHeight(28); // 카드 한 줄 높이
            models.add(model); // 데이터를 목록에 보관
            lists.add(list); // 목록 화면을 목록에 보관

            // 한 칸에서 카드를 고르면 다른 칸의 선택은 지운다 (선택은 항상 하나만)
            // 익명 클래스: ListSelectionListener 인터페이스를 이름 없는 클래스로 바로 구현해서 객체를 만든다.
            // 목록에서 선택이 바뀌면 자바가 valueChanged()를 자동으로 호출한다.
            final int columnIndex = i; // 익명 클래스 안에서 쓰려면 바뀌지 않는 변수여야 함
            list.addListSelectionListener(new ListSelectionListener() { // 카드 선택이 바뀌면 실행할 리스너 (익명 클래스)
                @Override
                public void valueChanged(ListSelectionEvent e) { // 선택이 바뀌면 자동 호출
                    if (!e.getValueIsAdjusting() && list.getSelectedIndex() != -1) { // 선택이 끝났고 실제로 고른 카드가 있으면
                        clearOtherSelections(columnIndex); // 다른 칸 선택 지우기
                    }
                }
            });

            countLabels[i] = new JLabel(TaskDAO.STATUS_LIST[i], JLabel.CENTER); // [업무 관리 담당] TaskDAO.STATUS_LIST로 칸 제목 글자 생성
            countLabels[i].setOpaque(true); // 배경색이 보이도록
            countLabels[i].setBackground(headerColors[i]); // 칸 제목 배경색
            countLabels[i].setFont(new Font("맑은 고딕", Font.BOLD, 14)); // 칸 제목 글꼴
            countLabels[i].setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6)); // 칸 제목 안쪽 여백

            JPanel columnPanel = new JPanel(new BorderLayout()); // 칸 하나를 담을 패널
            columnPanel.setBorder(BorderFactory.createLineBorder(headerColors[i].darker())); // 칸 테두리 (제목색보다 진하게)
            columnPanel.add(countLabels[i], BorderLayout.NORTH); // 위쪽에 칸 제목
            columnPanel.add(new JScrollPane(list), BorderLayout.CENTER); // 가운데에 스크롤되는 목록
            columnsPanel.add(columnPanel); // columnPanel를 columnsPanel에 추가
        }
        add(columnsPanel, BorderLayout.CENTER); // columnsPanel를 가운데에 붙임

        // 아래: 단계 이동 버튼
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER)); // 버튼을 가운데 정렬로 놓을 패널
        JButton prevButton = new JButton("← 이전 단계"); // 이전 단계 버튼
        JButton nextButton = new JButton("다음 단계 →"); // 다음 단계 버튼
        JButton refreshButton = new JButton("새로고침"); // 새로고침 버튼
        buttonPanel.add(prevButton); // prevButton를 buttonPanel에 추가
        buttonPanel.add(nextButton); // nextButton를 buttonPanel에 추가
        buttonPanel.add(refreshButton); // refreshButton를 buttonPanel에 추가
        add(buttonPanel, BorderLayout.SOUTH); // buttonPanel를 아래쪽에 붙임

        // 버튼을 누르면 자바가 actionPerformed()를 자동으로 호출한다 (익명 클래스로 ActionListener 구현)
        prevButton.addActionListener(new ActionListener() { // 이전 단계 버튼 리스너 (익명 클래스)
            @Override
            public void actionPerformed(ActionEvent e) { // 버튼을 누르면 자동 호출
                moveSelected(-1); // 왼쪽 칸으로
            }
        });
        nextButton.addActionListener(new ActionListener() { // 다음 단계 버튼 리스너 (익명 클래스)
            @Override
            public void actionPerformed(ActionEvent e) { // 버튼을 누르면 자동 호출
                // 흐름 [칸반 4] [다음 단계 →] 버튼 → moveSelected(1)
                moveSelected(1);  // 오른쪽 칸으로
            }
        });
        refreshButton.addActionListener(new ActionListener() { // 새로고침 버튼 리스너 (익명 클래스)
            @Override
            public void actionPerformed(ActionEvent e) { // 버튼을 누르면 자동 호출
                reload(); // 카드 다시 읽기
            }
        });

        // 흐름 [칸반 1] 화면을 만들면 reload()로 카드를 채움
        reload(); // 처음 카드 채우기
    }

    // 업무를 다시 읽어서 상태에 맞는 칸에 넣는다 (탭을 열 때 MainFrame에서도 호출)
    public void reload() { // 카드를 다시 읽어 칸에 나눠 담는 메서드
        try { // 오류가 날 수 있는 코드 시작
            // 흐름 [칸반 2] DB에서 카드 읽기 → KanbanDAO.loadCards(). 그다음 상태별 칸에 나눠 담음
            List<KanbanDAO.Card> cards = KanbanDAO.loadCards(conn, teamId); // DB에서 카드 목록 읽기 (KanbanDAO.loadCards)

            for (int i = 0; i < 3; i++) { // 칸 3개를
                models.get(i).clear(); // 비움
            }

            for (KanbanDAO.Card card : cards) { // 카드를 하나씩 꺼내서
                int column = columnOf(card.getStatus()); // 상태 글자 → 칸 번호
                models.get(column).addElement(card); // 그 칸에 카드 추가
            }

            // 칸 제목에 개수 표시: "진행 중 (2)"
            for (int i = 0; i < 3; i++) { // 칸 3개의 제목을
                countLabels[i].setText(TaskDAO.STATUS_LIST[i] + " (" + models.get(i).size() + ")"); // [업무 관리 담당] TaskDAO.STATUS_LIST + 카드 개수로 바꿈
            }

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "업무 불러오기 실패: " + e.getMessage()); // 실패 안내 팝업
        }
    }

    // 상태 글자 → 칸 번호 (0: 할 일, 1: 진행 중, 2: 완료)
    private int columnOf(String status) { // 상태 글자를 칸 번호로 바꾸는 메서드
        for (int i = 0; i < TaskDAO.STATUS_LIST.length; i++) { // [업무 관리 담당] TaskDAO.STATUS_LIST 배열을 차례로 보며
            if (TaskDAO.STATUS_LIST[i].equals(status)) { // 상태 글자가 같으면
                return i; // 그 번호 반환
            }
        }
        return 0; // 모르는 상태 값은 "할 일" 칸에 둔다
    }

    // 선택한 카드를 왼쪽(-1) 또는 오른쪽(+1) 칸으로 옮긴다
    private void moveSelected(int direction) { // 선택한 카드를 옆 칸으로 옮기는 메서드 (-1 왼쪽, +1 오른쪽)
        for (int i = 0; i < 3; i++) { // 칸 3개를 차례로 보며
            KanbanDAO.Card card = lists.get(i).getSelectedValue(); // 이 칸에서 선택된 카드
            if (card == null) { // 선택된 카드가 없으면
                continue; // 이 칸에는 선택된 카드가 없음
            }

            int target = i + direction; // 옮길 칸 번호
            if (target < 0 || target > 2) { // 0~2 칸을 벗어나면
                JOptionPane.showMessageDialog(this, "더 옮길 수 있는 단계가 없습니다."); // 안내 팝업
                return; // 메서드 끝냄
            }

            try { // 오류가 날 수 있는 코드 시작
                // 흐름 [칸반 5] DB의 상태를 바꿈 → TaskDAO.updateTaskStatus(), 그다음 reload()로 다시 그림
                TaskDAO.updateTaskStatus(conn, card.getTaskId(), TaskDAO.STATUS_LIST[target]); // [업무 관리 담당] TaskDAO.updateTaskStatus(): DB의 업무 상태 변경
                reload(); // 카드 다시 읽기
                selectCard(target, card.getTaskId()); // 옮긴 카드를 계속 선택해 둔다
            } catch (SQLException e) { // DB 오류가 나면 여기로 옴
                JOptionPane.showMessageDialog(this, "상태 변경 실패: " + e.getMessage()); // 실패 안내 팝업
            }
            return; // 카드를 하나 옮겼으니 끝냄
        }

        JOptionPane.showMessageDialog(this, "옮길 업무 카드를 먼저 선택하세요."); // 선택한 카드가 없을 때 안내
    }

    // 다른 칸들의 선택 지우기
    private void clearOtherSelections(int keepColumn) { // 다른 칸 선택 지우기 메서드
        for (int i = 0; i < 3; i++) { // 칸 3개를 차례로 보며
            if (i != keepColumn) { // 지킬 칸이 아니면
                lists.get(i).clearSelection(); // 선택 지우기
            }
        }
    }

    // 지정한 칸에서 업무 번호가 같은 카드를 선택
    private void selectCard(int column, int taskId) { // 지정한 칸에서 업무 번호로 카드를 선택하는 메서드
        DefaultListModel<KanbanDAO.Card> model = models.get(column); // 그 칸의 카드 데이터
        for (int i = 0; i < model.size(); i++) { // 카드를 하나씩 보며
            if (model.get(i).getTaskId() == taskId) { // 업무 번호가 같으면
                lists.get(column).setSelectedIndex(i); // 그 카드 선택
                return; // 찾았으니 끝냄
            }
        }
    }
}
