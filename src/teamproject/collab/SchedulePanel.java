package teamproject.collab; // 이 파일이 속한 패키지

import java.awt.BorderLayout; // BorderLayout: 위·아래·좌·우·가운데 배치
import java.awt.FlowLayout; // FlowLayout: 한 줄로 차례대로 배치
import java.awt.Font; // Font: 글꼴
import java.awt.GridLayout; // GridLayout: 격자(행·열) 배치
import java.awt.event.ActionEvent; // ActionEvent: 버튼 클릭 이벤트
import java.awt.event.ActionListener; // ActionListener: 버튼 클릭을 감지하는 인터페이스
import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.time.LocalDate; // LocalDate: 날짜(년-월-일)
import java.time.format.DateTimeParseException; // DateTimeParseException: 날짜 형식 오류

import javax.swing.BorderFactory; // BorderFactory: 테두리·여백 만들기
import javax.swing.JButton; // JButton: 버튼
import javax.swing.JLabel; // JLabel: 글자 표시
import javax.swing.JOptionPane; // JOptionPane: 팝업 창
import javax.swing.JPanel; // JPanel: 부품을 담는 판
import javax.swing.JScrollPane; // JScrollPane: 스크롤 영역
import javax.swing.JTable; // JTable: 표 화면
import javax.swing.JTextField; // JTextField: 한 줄 입력칸
import javax.swing.ListSelectionModel; // ListSelectionModel: 목록 선택 방식 상수
import javax.swing.table.DefaultTableModel; // DefaultTableModel: 표 데이터

// 팀 일정 화면 (중간발표 · 회의 · 마감 같은 팀 일정을 등록하고 D-day를 보여줌)
public class SchedulePanel extends JPanel { // JPanel을 상속한 일정 화면

    private final Connection conn; // DB 연결
    private final int teamId; // 팀 번호

    private DefaultTableModel tableModel; // 표 데이터
    private JTable scheduleTable; // 표 화면

    public SchedulePanel(Connection conn, int teamId) { // 일정 화면 생성자
        this.conn = conn; // 받은 DB 연결를 필드에 저장
        this.teamId = teamId; // 받은 팀 번호를 필드에 저장

        setLayout(new BorderLayout(5, 5)); // 바깥 배치 (간격 5)
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10)); // 가장자리 여백 10

        JLabel titleLabel = new JLabel("팀 일정  ·  시작일 순서로 보여주고 남은 날짜(D-day)를 계산합니다"); // 위쪽 제목 글자
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 15)); // 글꼴: 맑은 고딕, 굵게, 15
        add(titleLabel, BorderLayout.NORTH); // titleLabel를 위쪽에 붙임

        // 표: 칸을 직접 고칠 수 없게(isCellEditable false) 만든다
        // DefaultTableModel = 표에 들어갈 데이터, JTable = 그 데이터를 보여주는 표 화면
        // new DefaultTableModel(...) { ... } : DefaultTableModel을 상속한 익명 클래스로 isCellEditable()만 재정의
        String[] columns = {"번호", "일정명", "시작일", "종료일", "남은 날짜", "메모"}; // 표의 열 이름 6개
        tableModel = new DefaultTableModel(columns, 0) { // 표 데이터 (익명 클래스로 수정 막기)
            @Override
            public boolean isCellEditable(int row, int column) { // 칸을 고칠 수 있는지 묻는 메서드 재정의
                return false; // 항상 수정 불가
            }
        };
        scheduleTable = new JTable(tableModel); // 표 화면 생성
        scheduleTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); // 한 줄만 선택
        scheduleTable.setRowHeight(24); // 줄 높이 24
        scheduleTable.getColumnModel().getColumn(0).setPreferredWidth(40);   // 번호는 좁게
        scheduleTable.getColumnModel().getColumn(1).setPreferredWidth(200);  // 일정명은 넓게
        scheduleTable.getColumnModel().getColumn(5).setPreferredWidth(250);  // 메모도 넓게
        add(new JScrollPane(scheduleTable), BorderLayout.CENTER); // 표를 스크롤 영역에 넣어 가운데에 붙임

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT)); // 오른쪽 정렬 버튼 패널
        JButton addButton = new JButton("일정 등록"); // 일정 등록 버튼
        JButton editButton = new JButton("일정 수정"); // 일정 수정 버튼
        JButton deleteButton = new JButton("일정 삭제"); // 일정 삭제 버튼
        JButton refreshButton = new JButton("새로고침"); // 새로고침 버튼
        buttonPanel.add(addButton); // addButton를 buttonPanel에 추가
        buttonPanel.add(editButton); // editButton를 buttonPanel에 추가
        buttonPanel.add(deleteButton); // deleteButton를 buttonPanel에 추가
        buttonPanel.add(refreshButton); // refreshButton를 buttonPanel에 추가
        add(buttonPanel, BorderLayout.SOUTH); // buttonPanel를 아래쪽에 붙임

        // 버튼을 누르면 자바가 actionPerformed()를 자동으로 호출한다 (익명 클래스로 ActionListener 구현)
        addButton.addActionListener(new ActionListener() { // 등록 버튼 리스너 (익명 클래스)
            @Override
            public void actionPerformed(ActionEvent e) { // 버튼을 누르면 자동 호출
                // 흐름 [일정 1] [일정 등록] 버튼 → addSchedule()
                addSchedule(); // 일정 등록
            }
        });
        editButton.addActionListener(new ActionListener() { // 수정 버튼 리스너 (익명 클래스)
            @Override
            public void actionPerformed(ActionEvent e) { // 버튼을 누르면 자동 호출
                editSchedule(); // 일정 수정
            }
        });
        deleteButton.addActionListener(new ActionListener() { // 삭제 버튼 리스너 (익명 클래스)
            @Override
            public void actionPerformed(ActionEvent e) { // 버튼을 누르면 자동 호출
                deleteSchedule(); // 일정 삭제
            }
        });
        refreshButton.addActionListener(new ActionListener() { // 새로고침 버튼 리스너 (익명 클래스)
            @Override
            public void actionPerformed(ActionEvent e) { // 버튼을 누르면 자동 호출
                reload(); // 표 다시 채우기
            }
        });

        reload(); // 처음 표 채우기
    }

    // 표 다시 채우기 (탭을 열 때 MainFrame에서도 호출)
    public void reload() { // 표를 다시 채우는 메서드
        try { // 오류가 날 수 있는 코드 시작
            // 흐름 [일정 4] 표 다시 채우기 → ScheduleDAO.loadSchedules()
            ScheduleDAO.loadSchedules(conn, tableModel, teamId); // DB에서 읽어 표 채우기 (ScheduleDAO)
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "일정 불러오기 실패: " + e.getMessage()); // 실패 안내 팝업
        }
    }

    // [일정 등록]
    private void addSchedule() { // 일정 등록 메서드
        // 기본값: 오늘 하루짜리 일정
        LocalDate today = LocalDate.now(); // 오늘 날짜
        // 흐름 [일정 2] 입력창 → showDialog() (while로 검사)
        ScheduleDAO.ScheduleInfo input = showDialog("일정 등록", // 입력창 띄우기
                new ScheduleDAO.ScheduleInfo(0, "", today, today, "")); // 기본값: 오늘 하루짜리 빈 일정
        if (input == null) { // 취소했으면
            return; // 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작
            // 흐름 [일정 3] DB에 INSERT → ScheduleDAO.insertSchedule(), 그다음 reload()
            ScheduleDAO.insertSchedule(conn, teamId, input.getTitle(), // DB에 일정 저장
                    input.getStartDate(), input.getEndDate(), input.getMemo()); // 시작일·종료일·메모
            reload(); // 표 다시 채우기
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "등록 실패: " + e.getMessage()); // 실패 안내
        }
    }

    // [일정 수정]
    private void editSchedule() { // 일정 수정 메서드
        int scheduleId = getSelectedId(); // 선택한 일정 번호
        if (scheduleId == 0) { // 선택이 없으면
            return; // 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작
            ScheduleDAO.ScheduleInfo old = ScheduleDAO.findSchedule(conn, scheduleId); // DB에서 원래 내용 읽기
            if (old == null) { // 그새 삭제됐으면
                JOptionPane.showMessageDialog(this, "이미 삭제된 일정입니다."); // 안내
                reload(); // 표 다시 채우기
                return; // 끝냄
            }

            ScheduleDAO.ScheduleInfo input = showDialog("일정 수정", old); // 원래 내용이 채워진 입력창
            if (input == null) { // 취소했으면
                return; // 끝냄
            }

            boolean updated = ScheduleDAO.updateSchedule(conn, scheduleId, input.getTitle(), // DB에 수정 저장, 성공 여부 받기
                    input.getStartDate(), input.getEndDate(), input.getMemo()); // 시작일·종료일·메모
            if (!updated) { // 고친 줄이 없으면(그 사이 삭제됨)
                JOptionPane.showMessageDialog(this, "이미 삭제된 일정입니다."); // 삭제 안내
            }
            reload(); // 표 다시 채우기
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "수정 실패: " + e.getMessage()); // 실패 안내
        }
    }

    // [일정 삭제]
    private void deleteSchedule() { // 일정 삭제 메서드
        int scheduleId = getSelectedId(); // 선택한 일정 번호
        if (scheduleId == 0) { // 선택이 없으면
            return; // 끝냄
        }

        int row = scheduleTable.getSelectedRow(); // 선택한 줄 번호
        String title = tableModel.getValueAt(row, 1).toString(); // 그 줄의 일정명 (1번 칸)
        int answer = JOptionPane.showConfirmDialog(this, "\"" + title + "\" 일정을 삭제할까요?", // 정말 삭제할지 묻기
                "삭제 확인", JOptionPane.YES_NO_OPTION); // 예/아니오 버튼
        if (answer != JOptionPane.YES_OPTION) { // 예가 아니면
            return; // 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작
            ScheduleDAO.deleteSchedule(conn, scheduleId); // DB에서 삭제
            reload(); // 표 다시 채우기
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "삭제 실패: " + e.getMessage()); // 실패 안내
        }
    }

    // 선택한 줄의 일정 번호. 선택이 없으면 안내 후 0
    private int getSelectedId() { // 선택한 일정 번호를 돌려주는 메서드
        int row = scheduleTable.getSelectedRow(); // 선택한 줄 번호 (없으면 -1)
        if (row == -1) { // 선택이 없으면
            JOptionPane.showMessageDialog(this, "표에서 일정을 먼저 선택하세요."); // 안내
            return 0; // 0 반환
        }
        return (int) tableModel.getValueAt(row, 0); // 표 칸 값은 Object로 나오므로 int로 형변환
    }

    // 입력창을 띄워서 값을 받는다. 취소하면 null
    // 잘못 입력하면 안내하고 입력창을 다시 띄운다 (입력한 값은 그대로 유지)
    private ScheduleDAO.ScheduleInfo showDialog(String dialogTitle, ScheduleDAO.ScheduleInfo old) { // 일정 입력창 메서드 (취소하면 null)
        JTextField titleField = new JTextField(old.getTitle(), 20); // 일정명 입력칸 (원래 값)
        JTextField startField = new JTextField(old.getStartDate().toString()); // 시작일 입력칸
        JTextField endField = new JTextField(old.getEndDate().toString()); // 종료일 입력칸
        JTextField memoField = new JTextField(old.getMemo() == null ? "" : old.getMemo()); // 메모 입력칸 (null이면 빈 글자)

        JPanel panel = new JPanel(new GridLayout(4, 2, 5, 5)); // 4줄 2칸 격자 패널
        panel.add(new JLabel("일정명")); // '일정명' 글자 추가
        panel.add(titleField); // titleField를 panel에 추가
        panel.add(new JLabel("시작일 (yyyy-MM-dd)")); // '시작일 (yyyy-MM-dd)' 글자 추가
        panel.add(startField); // startField를 panel에 추가
        panel.add(new JLabel("종료일 (yyyy-MM-dd)")); // '종료일 (yyyy-MM-dd)' 글자 추가
        panel.add(endField); // endField를 panel에 추가
        panel.add(new JLabel("메모")); // '메모' 글자 추가
        panel.add(memoField); // memoField를 panel에 추가

        while (true) { // 올바르게 입력할 때까지 반복
            int result = JOptionPane.showConfirmDialog(this, panel, dialogTitle, // 입력창 띄우기
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE); // 확인/취소, 아이콘 없음
            if (result != JOptionPane.OK_OPTION) { // 확인이 아니면
                return null; // 취소
            }

            String title = titleField.getText().trim(); // 일정명
            if (title.isEmpty() || title.length() > 100) { // 비었거나 100자를 넘으면
                JOptionPane.showMessageDialog(this, "일정명은 1~100자로 입력하세요."); // 안내
                continue; // 다시 입력
            }

            LocalDate start; // 시작일 변수
            LocalDate end; // 종료일 변수
            try { // 오류가 날 수 있는 코드 시작
                // LocalDate.parse: "2026-11-26" 형식 글자를 날짜로 바꾼다 (형식이 틀리면 예외)
                start = LocalDate.parse(startField.getText().trim()); // 글자를 날짜로 바꿈
                end = LocalDate.parse(endField.getText().trim()); // 글자를 날짜로 바꿈
            } catch (DateTimeParseException e) { // 날짜 형식이 틀리면 여기로 옴
                JOptionPane.showMessageDialog(this, "날짜는 2026-11-26 형식으로 입력하세요."); // 형식 안내
                continue; // 입력창 다시
            }

            if (end.isBefore(start)) { // 종료일이 시작일보다 앞이면
                JOptionPane.showMessageDialog(this, "종료일은 시작일과 같거나 뒤여야 합니다."); // 안내
                continue; // 입력창 다시
            }

            return new ScheduleDAO.ScheduleInfo(old.getScheduleId(), title, start, end, // 입력값으로 일정 객체를 만들어 반환
                    memoField.getText().trim()); // 메모
        }
    }
}
