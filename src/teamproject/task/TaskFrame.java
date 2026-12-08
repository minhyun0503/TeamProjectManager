package teamproject.task; // 이 파일이 속한 패키지

import javax.swing.JFrame; // JFrame: 창
import javax.swing.JTable; // JTable: 표 화면
import javax.swing.JScrollPane; // JScrollPane: 스크롤 영역
import javax.swing.table.DefaultTableModel; // DefaultTableModel: 표 데이터
import javax.swing.table.TableColumn; // TableColumn: 표의 열 하나
import javax.swing.table.TableCellRenderer; // TableCellRenderer: 표 칸을 그리는 부품
import javax.swing.SwingUtilities; // SwingUtilities: 스윙 도우미 기능

import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.SQLException; // SQLException: DB 관련 오류
import javax.swing.JOptionPane; // JOptionPane: 팝업 창

// [업무 관리 추가] 등록 · 수정 · 삭제 화면에서 사용하는 클래스
import java.awt.BorderLayout; // BorderLayout: 위·아래·좌·우·가운데 배치
import java.awt.FlowLayout; // FlowLayout: 한 줄로 차례대로 배치
import java.awt.GridBagConstraints; // GridBagConstraints: GridBagLayout 칸 설정
import java.awt.GridBagLayout; // GridBagLayout: 칸마다 위치를 정하는 배치
import java.awt.Insets; // Insets: 안쪽 여백 값
import java.time.LocalDate; // LocalDate: 날짜(년-월-일)
import java.time.format.DateTimeParseException; // DateTimeParseException: 날짜 형식 오류
import java.util.List; // List: 목록 인터페이스
import javax.swing.JButton; // JButton: 버튼
import javax.swing.JComboBox; // JComboBox: 선택 상자
import javax.swing.JLabel; // JLabel: 글자 표시
import javax.swing.JPanel; // JPanel: 부품을 담는 판
import javax.swing.JTextArea; // JTextArea: 여러 줄 입력칸
import javax.swing.JTextField; // JTextField: 한 줄 입력칸
import teamproject.progress.InlineProgressPanel; // 진행률 담당 InlineProgressPanel 클래스를 쓰려고 가져옴
import teamproject.member.MemberFrame; // 로그인·팀원 관리 담당 MemberFrame 클래스를 쓰려고 가져옴

public class TaskFrame extends JFrame { //업무 관리 화면(GUI) 담당 클래스 | extends 키워드 :  JFrame의 기능 상속

    // taskTable과 tableModel을 잘구분해서 코드 이해하기.
    private JTable taskTable; //데이터를 화면에 어떻게 표로 보여주는지, 창
    private DefaultTableModel tableModel; //어떤 데이터를 담고 있는지, 데이터

    // [업무 관리 추가] 등록·수정·삭제 메서드에서도 DB가 필요해서 생성자에서 받은 연결을 필드에 저장
    private Connection conn; // DB 연결

    // [업무 관리 추가] 현재 팀 번호. 지금은 MemberFrame 호출부와 같이 1번 팀으로 고정.
    // 팀 선택 기능이 완성되면 생성자로 전달받도록 바꾼다.
    private int teamId; // 팀 번호 [DB·공통 담당 수정: 1 고정 → 생성자로 받음]

    // ===== DB·공통 담당 코드 시작 =====
    // [새로고침 수정] 진행률 패널. 업무 목록을 새로 읽을 때 진행률 · 마감 안내도 함께 갱신한다.
    private InlineProgressPanel progressPanel; // [진행률 담당] InlineProgressPanel 객체를 기억할 필드
    // ===== DB·공통 담당 코드 끝 =====

    // 업무 관리 화면 생성
    public TaskFrame(Connection conn, int teamId) throws SQLException{ // 업무 관리 화면 생성자 [DB·공통 담당 수정: 팀 번호 매개변수 추가]

        this.conn = conn; // [업무 관리 추가] 전달받은 DB 연결 저장
        this.teamId = teamId; // [DB·공통 담당 추가] 전달받은 팀 번호 저장

        setTitle("팀프로젝트 관리 프로그램"); //프로그램 창 제목 지정
        setSize(800, 500); // 창 크기 : 800x500
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); //창 닫을 때 프로그램 종료
        setLocationRelativeTo(null); //화면 중앙에 창 배치

    
    
        // 표의 열 이름 설정
        String[] columns = { // 표의 열 이름
        		"번호", "업무명", "담당자", "마감일", "상태" // 열 5개
        };
    
        // new DefaultTableModel(...) { ... } : DefaultTableModel을 상속한 익명 클래스로 isCellEditable()만 재정의
        tableModel = new DefaultTableModel(columns, 0) {//열 이름을 표시하고, 기본 데이터는 0
            @Override
            public boolean isCellEditable(int row, int column) {//사용자가 표의 셀을 직접 수정못하게 하는 코드
                return false; // 항상 수정 불가
            }
        };

        taskTable = new JTable(tableModel); //화면에 보이는 표를 생성 (이 시점까지 표안에 데이터 x)
        
        JScrollPane scrollPane = new JScrollPane(taskTable); //taskTable을 스크롤 가능한 영역 안에 추가
        
        // ===== 로그인·팀원 관리 담당 코드 시작 =====
     // 업무 목록 더블클릭 시 팀원 관리창 열기
        // MouseAdapter를 상속한 익명 클래스: 필요한 mouseClicked()만 재정의한다
        taskTable.addMouseListener(new java.awt.event.MouseAdapter() {//더블 클릭 시 실행할 동작 등록하는 메서드
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) { // 마우스를 클릭하면 자동 호출
                if (e.getClickCount() == 2) {//클릭이 2번???
                    try { // 오류가 날 수 있는 코드 시작
                        System.out.println("더블클릭 감지"); // 콘솔에 확인 글자 출력
                        MemberFrame frame = new MemberFrame(conn, teamId);//조회된 업무현황 표를 더블 클릭 시 해당 팀원을 표시 [DB·공통 담당 수정: 1 → teamId]
                        frame.setVisible(true); // 팀원 관리 창 보이기
                    } catch (SQLException ex) { // DB 오류가 나면 여기로 옴
                        ex.printStackTrace(); // 오류 내용을 콘솔에 출력
                        JOptionPane.showMessageDialog(TaskFrame.this, ex.getMessage()); // TaskFrame.this: 익명 클래스 바깥의 TaskFrame 객체
                    }
                }
            }
        });
        // ===== 로그인·팀원 관리 담당 코드 끝 =====

        add(scrollPane, BorderLayout.CENTER); //Swing 창 가운데에 스크롤 가능한 표 배치

        // [업무 관리 추가] 화면 아래에 업무 등록 · 수정 · 삭제 · 완료 처리 버튼 배치
        JButton addButton = new JButton("업무 등록"); // 업무 등록 버튼
        JButton updateButton = new JButton("업무 수정"); // 업무 수정 버튼
        JButton deleteButton = new JButton("업무 삭제"); // 업무 삭제 버튼
        JButton completeButton = new JButton("완료 처리"); // 완료 처리 버튼

        // 버튼을 누르면 해당 기능 실행
        // e -> registerTask() 는 람다식: "이벤트 e가 오면 registerTask()를 실행"하는 ActionListener를 짧게 쓴 문법
        // 흐름 [업무 1] [업무 등록] 버튼 → registerTask() 실행
        addButton.addActionListener(e -> registerTask()); // 누르면 registerTask() (람다식)
        updateButton.addActionListener(e -> updateTask()); // 누르면 updateTask() (람다식)
        deleteButton.addActionListener(e -> deleteTask()); // 누르면 deleteTask() (람다식)
        completeButton.addActionListener(e -> completeTask()); // 누르면 completeTask() (람다식)

        JPanel buttonPanel = new JPanel(new FlowLayout()); // 버튼 패널
        buttonPanel.add(addButton); // addButton를 buttonPanel에 추가
        buttonPanel.add(updateButton); // updateButton를 buttonPanel에 추가
        buttonPanel.add(deleteButton); // deleteButton를 buttonPanel에 추가
        buttonPanel.add(completeButton); // completeButton를 buttonPanel에 추가

        add(buttonPanel, BorderLayout.SOUTH); // 버튼 패널을 화면 아래에 배치
        // 흐름 [업무 0] 화면을 만들 때 업무 목록을 처음 채움 → TaskDAO.loadTasks()
        TaskDAO.loadTasks(conn, tableModel, teamId); //taskDAO클래스에서 tableModel(표)에 데이터 채워넣는 단계 [DB·공통 담당 수정: 팀 번호 전달]
        // ===== 진행률 담당 코드 시작 =====
        progressPanel = InlineProgressPanel.attach(this, conn, tableModel, teamId); // [이*주 추가] 진행률 연결
        // ===== 진행률 담당 코드 끝 =====

        // ===== DB·공통 담당 코드 시작 =====
        // [열 너비 추가] 표 내용이 바뀔 때마다(조회, 등록, 수정 등) 열 너비를 글자 길이에 맞춘다
        // 람다식 + 메서드 참조(this::fitColumns): 표 내용이 바뀌면 fitColumns()를 실행하라는 뜻
        // SwingUtilities.invokeLater(...): 표 갱신이 끝난 뒤 화면 처리 순서에 맞춰 실행하도록 미뤄 둔다
        tableModel.addTableModelListener(e -> SwingUtilities.invokeLater(this::fitColumns)); // 표 내용이 바뀌면 fitColumns() 실행 (람다식 + 메서드 참조)
        fitColumns(); // 처음 화면을 열 때도 한 번 맞춘다
        // ===== DB·공통 담당 코드 끝 =====
    }

    // ===== DB·공통 담당 코드 시작 =====
    // [새로고침 수정] 업무 목록 + 진행률 + 마감 안내를 한 번에 새로 읽는다.
    // 예전에는 등록 · 수정 · 삭제 후 표만 다시 채워서 "마감 안내" 열이 비고 진행률이 옛날 값으로 남았다.
    // 통합 화면(MainFrame)에서 업무 관리 탭을 열 때도 호출한다.
    public void reload() { // 업무 표·진행률·마감 안내를 새로 읽는 메서드
        // 흐름 [업무 8] 진행률 패널의 refresh()로 이동
        progressPanel.refresh(); // [진행률 담당] InlineProgressPanel.refresh() 호출
    }
    // ===== DB·공통 담당 코드 끝 =====

    // ================================================================
    // [업무 관리 추가] 업무 등록 · 수정 · 삭제 · 완료 처리
    // ================================================================

    // ===== DB·공통 담당 코드 시작 =====
    // [열 너비 추가] 각 열의 너비를 안에 들어 있는 글자(열 이름 포함) 중 가장 긴 것에 맞춘다.
    // 업무명이나 담당자 이름이 길어도 잘리지 않고, 짧은 열(번호 등)은 좁게 유지된다.
    // TableCellRenderer(스윙): 표의 칸 하나를 그려 주는 부품. 그려질 크기(getPreferredSize)로 글자 너비를 잰다.
    private void fitColumns() { // 열 너비를 글자 길이에 맞추는 메서드

        for (int col = 0; col < taskTable.getColumnCount(); col++) { // 열을 하나씩

            TableColumn column = taskTable.getColumnModel().getColumn(col); // 이 열 객체

            // 1. 열 이름(머리글)의 너비로 시작
            TableCellRenderer headerRenderer = taskTable.getTableHeader().getDefaultRenderer(); // 머리글을 그리는 부품
            int width = headerRenderer.getTableCellRendererComponent( // 머리글 글자 너비 재기
                    taskTable, column.getHeaderValue(), false, false, -1, col) // 이 열의 머리글 값으로
                    .getPreferredSize().width; // 그려질 너비

            // 2. 모든 행의 글자 너비 중 가장 큰 값을 찾는다
            for (int row = 0; row < taskTable.getRowCount(); row++) { // 줄을 하나씩
                TableCellRenderer renderer = taskTable.getCellRenderer(row, col); // 이 칸을 그리는 부품
                int cellWidth = taskTable.prepareRenderer(renderer, row, col) // 칸 글자 너비 재기
                        .getPreferredSize().width; // 그려질 너비
                width = Math.max(width, cellWidth); // 더 큰 값을 남김
            }

            // 3. 좌우 여백 20픽셀을 더해서 열 너비로 지정
            column.setPreferredWidth(width + 20); // 열 너비 = 가장 긴 글자 + 여백 20
        }
    }
    // ===== DB·공통 담당 코드 끝 =====

    // 표에서 선택한 업무의 번호(task_id)를 돌려준다. 선택한 행이 없으면 -1
    private int getSelectedTaskId() { // 선택한 업무 번호를 돌려주는 메서드

        // 표에서 선택한 행 번호 가져오기 (선택이 없으면 -1)
        int selectedRow = taskTable.getSelectedRow(); // 선택한 줄 번호

        if (selectedRow == -1) { // 선택이 없으면
            return -1; // -1 반환
        }

        // 표의 0번 칸(번호)이 업무 번호(task_id)이다
        return Integer.parseInt(tableModel.getValueAt(selectedRow, 0).toString()); // 0번 칸(번호)을 정수로 바꿔 반환
    }

    // 업무 등록 버튼을 눌렀을 때 실행되는 메서드
    private void registerTask() { // 업무 등록 메서드

        try { // 오류가 날 수 있는 코드 시작
            // 빈 입력창을 띄워서 새 업무 정보를 입력받는다 (취소하면 null)
            // 흐름 [업무 2] 입력창 띄우기 → showTaskInputDialog()로 이동
            TaskDAO.TaskInfo input = showTaskInputDialog("업무 등록", null); // 빈 입력창 띄우기

            if (input == null) { // 취소했으면
                return; // 끝냄
            }

            // DAO를 호출하여 DB에 업무 등록
            // 흐름 [업무 5] DB에 INSERT → TaskDAO.insertTask()로 이동
            TaskDAO.insertTask( // DB에 업무 저장
                    conn, teamId, // 연결, 팀
                    input.getTitle(), input.getDescription(), // 업무명, 설명
                    input.getAssigneeId(), input.getStatus(), input.getDueDate() // 담당자, 상태, 마감일
            );

            JOptionPane.showMessageDialog(this, "업무 등록 성공!"); // 성공 안내

            // 업무 목록 새로고침 (진행률 · 마감 안내 포함)
            // 흐름 [업무 7] 표·진행률 새로 읽기 → reload()
            reload(); // 표·진행률 새로 읽기

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "업무 등록 실패: " + e.getMessage()); // 실패 안내
        }
    }

    // 선택한 업무의 내용을 수정하는 메서드
    private void updateTask() { // 업무 수정 메서드

        int taskId = getSelectedTaskId(); // 선택한 업무 번호

        // 선택한 업무가 없으면 안내 메시지 표시
        if (taskId == -1) { // 선택이 없으면
            JOptionPane.showMessageDialog(this, "수정할 업무를 선택하세요."); // 안내
            return; // 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작
            // 선택한 업무의 현재 내용을 DB에서 조회 (설명, 담당자 번호는 표에 없어서 따로 조회)
            TaskDAO.TaskInfo old = TaskDAO.findTask(conn, taskId); // DB에서 기존 내용 읽기

            if (old == null) { // 그새 삭제됐으면
                JOptionPane.showMessageDialog(this, "이미 삭제된 업무입니다."); // 안내
                reload(); // 표 새로 읽기
                return; // 끝냄
            }

            // 기존 내용이 채워진 입력창을 띄운다 (취소하면 null)
            TaskDAO.TaskInfo input = showTaskInputDialog("업무 수정", old); // 기존 내용이 채워진 입력창

            if (input == null) { // 취소했으면
                return; // 끝냄
            }

            // DAO를 호출하여 DB 정보 수정
            boolean updated = TaskDAO.updateTask( // DB에 수정 저장 (바뀌면 true)
                    conn, taskId, // 연결, 업무 번호
                    input.getTitle(), input.getDescription(), // 업무명, 설명
                    input.getAssigneeId(), input.getStatus(), input.getDueDate() // 담당자, 상태, 마감일
            );

            if (updated) { // 수정됐으면
                JOptionPane.showMessageDialog(this, "업무 수정 성공!"); // 성공 안내
            } else {
                JOptionPane.showMessageDialog(this, "이미 삭제되었거나 존재하지 않는 업무입니다."); // 바뀐 줄이 없을 때 안내
            }

            // 업무 목록 새로고침 (진행률 · 마감 안내 포함)
            reload(); // 표·진행률 새로 읽기

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "업무 수정 실패: " + e.getMessage()); // 실패 안내
        }
    }

    // 선택한 업무를 삭제하는 메서드
    private void deleteTask() { // 업무 삭제 메서드

        int taskId = getSelectedTaskId(); // 선택한 업무 번호

        // 선택한 업무가 없으면 안내
        if (taskId == -1) { // 선택이 없으면
            JOptionPane.showMessageDialog(this, "삭제할 업무를 선택하세요."); // 안내
            return; // 끝냄
        }

        // 실수로 지우는 것을 막기 위한 삭제 확인창
        int result = JOptionPane.showConfirmDialog( // 정말 삭제할지 묻기
                this, // 이 창 가운데
                "선택한 업무를 삭제하시겠습니까?", // 안내 글자
                "업무 삭제", // 제목
                JOptionPane.YES_NO_OPTION // 예/아니오 버튼
        );

        // 아니오를 누르면 종료
        if (result != JOptionPane.YES_OPTION) { // 예가 아니면
            return; // 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작
            // DB에서 업무 삭제
            TaskDAO.deleteTask(conn, taskId); // DB에서 삭제

            JOptionPane.showMessageDialog(this, "업무가 삭제되었습니다."); // 삭제 안내

            // 업무 목록 새로고침 (진행률 · 마감 안내 포함)
            reload(); // 표·진행률 새로 읽기

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "삭제 오류: " + e.getMessage()); // 실패 안내
        }
    }

    // 선택한 업무를 한 번에 '완료' 상태로 바꾸는 메서드
    private void completeTask() { // 완료 처리 메서드

        int taskId = getSelectedTaskId(); // 선택한 업무 번호

        if (taskId == -1) { // 선택이 없으면
            JOptionPane.showMessageDialog(this, "완료 처리할 업무를 선택하세요."); // 안내
            return; // 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작
            // 상태 컬럼만 '완료'로 변경
            // 흐름 [업무 완료] 상태만 '완료'로 바꿈 → TaskDAO.updateTaskStatus()
            TaskDAO.updateTaskStatus(conn, taskId, TaskDAO.STATUS_DONE); // 상태를 '완료'로 변경

            JOptionPane.showMessageDialog(this, "완료 처리되었습니다."); // 완료 안내

            // 업무 목록 새로고침 (진행률 · 마감 안내 포함)
            reload(); // 표·진행률 새로 읽기

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "완료 처리 오류: " + e.getMessage()); // 실패 안내
        }
    }

    // 업무 등록 / 수정에서 함께 사용하는 입력창.
    //  - old가 null이면 등록(빈 입력창), old가 있으면 수정(기존 내용이 채워진 입력창)
    //  - 입력값이 올바르면 TaskInfo로 돌려주고, 취소하면 null을 돌려준다.
    //  - 입력값이 잘못되면 안내 후 같은 입력창을 다시 띄운다 (입력했던 내용은 그대로 남아 있음)
    private TaskDAO.TaskInfo showTaskInputDialog(String dialogTitle, TaskDAO.TaskInfo old) // 업무 입력창 메서드 (old가 null이면 등록, 있으면 수정)
            throws SQLException { // DB 오류는 호출한 쪽으로 넘김

        // 담당자 선택 목록: 현재 팀의 팀원들
        // 흐름 [업무 3] 담당자 후보(팀원)를 DB에서 읽음 → TaskDAO.getTeamMembers()
        List<TaskDAO.Assignee> members = TaskDAO.getTeamMembers(conn, teamId); // 담당자 후보(팀원 목록) 읽기

        if (members.isEmpty()) { // 팀원이 없으면
            JOptionPane.showMessageDialog(this, "이 팀에 등록된 팀원이 없어 담당자를 지정할 수 없습니다."); // 안내
            return null; // 없으면 null 반환
        }

        // ----- 입력창에 사용할 컴포넌트 생성 -----
        JTextField titleField = new JTextField(20);                       // 업무명
        JTextArea descArea = new JTextArea(3, 20);                        // 설명 (여러 줄)
        JComboBox<TaskDAO.Assignee> assigneeBox =                         // 담당자 (이름으로 선택)
                new JComboBox<>(members.toArray(new TaskDAO.Assignee[0])); // toArray: List를 배열로 바꿈 (JComboBox가 배열을 받음)
        JTextField dueField = new JTextField(10);                         // 마감일 (예: 2026-12-31)
        JComboBox<String> statusBox = new JComboBox<>(TaskDAO.STATUS_LIST); // 상태

        // 수정이면 기존 내용을 입력창에 채워 넣는다
        if (old != null) { // 수정이면 기존 값 채우기
            titleField.setText(old.getTitle()); // 업무명
            descArea.setText(old.getDescription() == null ? "" : old.getDescription()); // 설명 (null이면 빈 글자)
            dueField.setText(old.getDueDate().toString()); // yyyy-MM-dd 형식으로 표시
            statusBox.setSelectedItem(old.getStatus()); // 상태

            // 콤보박스 항목 중 회원 번호가 같은 팀원을 찾아 선택 상태로 만든다
            for (TaskDAO.Assignee a : members) { // 팀원을 하나씩 보며
                if (a.getUserId() == old.getAssigneeId()) { // 담당자 번호가 같으면
                    assigneeBox.setSelectedItem(a); // 그 팀원 선택
                    break; // 반복 끝냄
                }
            }
        }

        // ----- 입력 항목을 배치할 패널 -----
        // GridBagLayout(스윙): 칸마다 위치(gridx, gridy)와 늘어나는 비율(weightx)을 정해 배치하는 레이아웃
        JPanel panel = new JPanel(new GridBagLayout()); // 입력칸 패널 (GridBagLayout)
        GridBagConstraints g = new GridBagConstraints(); // 칸 설정 객체
        g.insets = new Insets(3, 3, 3, 3); // 칸 바깥 여백 3
        g.fill = GridBagConstraints.HORIZONTAL; // 가로로 꽉 채움

        addInputRow(panel, g, 0, "업무명 *", titleField); // 1줄: 업무명
        addInputRow(panel, g, 1, "설명", new javax.swing.JScrollPane(descArea)); // 2줄: 설명 (스크롤)
        addInputRow(panel, g, 2, "담당자 *", assigneeBox); // 3줄: 담당자
        addInputRow(panel, g, 3, "마감일 * (yyyy-MM-dd)", dueField); // 4줄: 마감일
        addInputRow(panel, g, 4, "상태", statusBox); // 5줄: 상태

        // ----- 입력창을 띄우고, 입력값이 올바를 때까지 반복 -----
        // 흐름 [업무 4] 입력값 검사. 통과하면 TaskInfo 객체를 돌려줌 → 다시 registerTask()
        while (true) { // 올바르게 입력할 때까지 반복

            int result = JOptionPane.showConfirmDialog( // 입력창 띄우기
                    this, // 이 창 가운데
                    panel, // 입력칸 패널
                    dialogTitle, // 제목
                    JOptionPane.OK_CANCEL_OPTION // 확인/취소 버튼
            );

            // 취소 버튼을 누르면 null 반환
            if (result != JOptionPane.OK_OPTION) { // 확인이 아니면
                return null; // 없으면 null 반환
            }

            // 입력값 가져오기
            String title = titleField.getText().trim(); // 업무명
            String description = descArea.getText().trim(); // 설명
            String dueText = dueField.getText().trim(); // 마감일 글자

            // 업무명 검사 (DB 컬럼이 VARCHAR(100)이라 길이 제한)
            if (title.isEmpty()) { // 업무명이 비었으면
                JOptionPane.showMessageDialog(this, "업무명을 입력하세요."); // 안내
                continue; // 입력창 다시 띄우기
            }
            if (title.length() > 100) { // 100자를 넘으면
                JOptionPane.showMessageDialog(this, "업무명은 100자 이하로 입력하세요."); // 안내
                continue; // 입력창 다시
            }

            // 마감일 검사 (tasks.due_date가 NOT NULL이라 필수)
            if (dueText.isEmpty()) { // 마감일이 비었으면
                JOptionPane.showMessageDialog(this, "마감일을 입력하세요."); // 안내
                continue; // 입력창 다시
            }

            LocalDate dueDate; // 마감일 변수
            try { // 오류가 날 수 있는 코드 시작
                dueDate = LocalDate.parse(dueText); // yyyy-MM-dd 형식만 허용
            } catch (DateTimeParseException e) { // 날짜 형식이 틀리면 여기로 옴
                JOptionPane.showMessageDialog(this, "마감일 형식이 올바르지 않습니다. 예) 2026-12-31"); // 형식 안내
                continue; // 입력창 다시
            }

            // 새로 등록하는 업무의 마감일이 과거이면 막는다 (수정은 허용)
            if (old == null && dueDate.isBefore(LocalDate.now())) { // 새 업무인데 마감일이 오늘보다 앞이면
                JOptionPane.showMessageDialog(this, "마감일은 오늘 이후로 설정하세요."); // 안내
                continue; // 입력창 다시
            }

            // 모든 검사를 통과하면 입력한 내용을 TaskInfo로 묶어서 반환
            TaskDAO.Assignee assignee = (TaskDAO.Assignee) assigneeBox.getSelectedItem(); // 고른 담당자 (Object → Assignee 형변환)

            return new TaskDAO.TaskInfo( // 입력값으로 TaskInfo 객체를 만들어 반환
                    old == null ? 0 : old.getTaskId(), // 번호 (새 업무면 0)
                    title, // 업무명
                    description, // 설명
                    assignee.getUserId(), // 담당자 번호
                    (String) statusBox.getSelectedItem(), // 상태
                    dueDate // 마감일
            );
        }
    }

    // 입력창의 한 줄(왼쪽 항목 이름 + 오른쪽 입력칸)을 추가하는 도우미 메서드
    private void addInputRow(JPanel panel, GridBagConstraints g, int row, // 입력창 한 줄 추가 도우미 메서드
                             String label, java.awt.Component field) { // 항목 이름과 입력칸
        g.gridy = row; // 몇 번째 줄인지
        g.gridx = 0; g.weightx = 0; panel.add(new JLabel(label), g); // 왼쪽: 항목 이름
        g.gridx = 1; g.weightx = 1; panel.add(field, g);             // 오른쪽: 입력칸
    }
}
