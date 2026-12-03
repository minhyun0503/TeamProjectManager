package teamproject.member; // 이 파일이 속한 패키지


// Swing 화면 관련 클래스
import javax.swing.JFrame; // JFrame: 창
import javax.swing.JTable; // JTable: 표 화면
import javax.swing.JScrollPane; // JScrollPane: 스크롤 영역
import javax.swing.table.DefaultTableModel; // DefaultTableModel: 표 데이터

// 데이터베이스 관련 클래스
import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.SQLException; // SQLException: DB 관련 오류

import javax.swing.JButton; // JButton: 버튼
import javax.swing.JOptionPane; // JOptionPane: 팝업 창
import javax.swing.JPanel; // JPanel: 부품을 담는 판
import javax.swing.JTextField; // JTextField: 한 줄 입력칸
import javax.swing.JPasswordField; // JPasswordField: 비밀번호 입력칸(글자 가림)
import javax.swing.JLabel; // JLabel: 글자 표시
import javax.swing.JComboBox; // JComboBox: 선택 상자
import java.awt.BorderLayout; // BorderLayout: 위·아래·좌·우·가운데 배치
import java.awt.GridLayout; // GridLayout: 격자(행·열) 배치
import java.awt.FlowLayout; // FlowLayout: 한 줄로 차례대로 배치

import teamproject.login.MyInfoDialog; // 로그인·팀원 담당 내 정보 창을 쓰려고 가져옴

public class MemberFrame extends JFrame { // JFrame을 상속한 팀원 관리 화면
	
	// 현재 데이터베이스 연결 객체
	private Connection conn; // DB 연결

	// 현재 조회 중인 팀 번호
	private int teamId; // 팀 번호

	// 팀원 등록 버튼
	private JButton addButton; //팀원 추가 버튼
	private JButton updateButton; //팀원 수정 버튼
	private JButton deleteButton; // 팀원 삭제 버튼

    // 팀원 목록을 표시할 표
    private JTable memberTable; // 팀원 표 화면

    // 표의 데이터를 관리할 모델
    private DefaultTableModel tableModel; //유의 : taskFrame의 tableModel처럼 동작

    // 팀원 관리 화면 생성
    public MemberFrame(Connection conn, int teamId) throws SQLException { // 팀원 관리 화면 생성자
    	
    	// 전달받은 DB 연결과 팀 번호 저장
    	this.conn = conn; // 받은 DB 연결를 필드에 저장
    	this.teamId = teamId; // 받은 팀 번호를 필드에 저장

        // 창 제목 설정
        setTitle("팀프로젝트 팀원 관리"); // 창 제목

        // 창 크기 설정
        setSize(800, 500); // 창 크기 800x500

        // 창 닫을 때 프로그램 종료
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); // X를 누르면 이 창만 닫힘

        // 화면 중앙에 창 배치
        setLocationRelativeTo(null); // 창을 화면 가운데에 배치

        // 표의 열 이름 설정
        String[] columns = { // 표의 열 이름
            "회원 번호", "아이디", "이름", // 열 1~3
            "학번", "역할", "가입일" // 열 4~6
        };

        // 표 데이터 모델 생성
        tableModel = new DefaultTableModel(columns, 0); // 표 데이터 생성 (처음엔 0줄)

        // 표 화면 생성
        memberTable = new JTable(tableModel); // 표 화면 생성
        memberTable.setDefaultEditor(Object.class, null); // 표 칸을 직접 고치지 못하게 편집기 제거

        // 표에 스크롤 기능 추가
        JScrollPane scrollPane = new JScrollPane(memberTable); // 표를 스크롤 영역에 넣음

        // 팀원 등록 버튼 생성
        addButton = new JButton("팀원 등록"); // 등록 버튼

        // 버튼 클릭 시 등록 기능 실행
        // e -> registerMember() 는 람다식: "이벤트 e가 오면 registerMember()를 실행"하는 ActionListener를 짧게 쓴 문법
        // (new ActionListener() { public void actionPerformed(ActionEvent e) { registerMember(); } } 와 같은 뜻)
        // 흐름 [팀원 1] [팀원 등록] 버튼 → registerMember()
        addButton.addActionListener(e -> registerMember()); // 누르면 registerMember() (람다식)

        // 표를 화면 가운데에 배치
        add(scrollPane, BorderLayout.CENTER); // scrollPane를 가운데에 붙임

        // 버튼들을 담을 패널 생성
        JPanel buttonPanel = new JPanel(new FlowLayout()); // 버튼 패널

        // 팀원 수정 버튼 생성
        updateButton = new JButton("팀원 수정"); // 수정 버튼

        // 수정 버튼 클릭 시 수정 기능 실행
        updateButton.addActionListener(e -> updateMember()); // 누르면 updateMember() (람다식)
        
        // 팀원 삭제 버튼 생성
        deleteButton = new JButton("팀원 삭제"); // 삭제 버튼

        // 삭제 버튼 클릭 시 삭제 기능 실행
        deleteButton.addActionListener(e -> deleteMember()); // 누르면 deleteMember() (람다식)

        // 등록 버튼과 수정 버튼을 패널에 추가
        buttonPanel.add(addButton); // addButton를 buttonPanel에 추가
        buttonPanel.add(updateButton); // updateButton를 buttonPanel에 추가
        buttonPanel.add(deleteButton); // deleteButton를 buttonPanel에 추가

        // ===== 내 정보 · 비밀번호 변경 버튼 (로그인·팀원 담당) =====
        // 로그인한 본인의 이름·비밀번호를 바꾸는 창을 연다
        JButton myInfoButton = new JButton("내 정보"); // 내 정보 버튼
        // 흐름 [내 정보 0] [내 정보] 버튼 → MyInfoDialog.open()
        myInfoButton.addActionListener(e -> openMyInfo()); // 누르면 openMyInfo() (람다식)
        buttonPanel.add(myInfoButton); // myInfoButton를 buttonPanel에 추가

        // 버튼 패널을 화면 아래에 배치
        add(buttonPanel, BorderLayout.SOUTH); // buttonPanel를 아래쪽에 붙임

        // DB에서 팀원 목록을 가져와 표에 표시
        MemberDAO.loadMembers(conn, tableModel, teamId); // DB에서 팀원 목록을 읽어 표 채우기
    }

    // 팀원 등록 버튼을 눌렀을 때 실행되는 메서드
    private void registerMember() { // 팀원 등록 메서드

        // 입력창에 사용할 텍스트 필드 생성
        JTextField loginIdField = new JTextField(); // 아이디 입력칸
        JPasswordField passwordField = new JPasswordField(); // 비밀번호 입력칸
        JTextField nameField = new JTextField(); // 이름 입력칸

        // 팀원 역할을 선택하는 콤보박스
        String[] roles = {"조원", "부조장", "팀장"}; // 역할 목록
        JComboBox<String> roleBox = new JComboBox<>(roles); // 역할 선택 상자

        // 입력 항목을 배치할 패널 생성
        JPanel panel = new JPanel(new GridLayout(4, 2, 5, 5)); // 4줄 2칸 격자 패널

        // 입력 항목과 입력창을 패널에 추가
        panel.add(new JLabel("아이디(학번):")); // '아이디(학번):' 글자 추가
        panel.add(loginIdField); // loginIdField를 panel에 추가

        panel.add(new JLabel("비밀번호:")); // '비밀번호:' 글자 추가
        panel.add(passwordField); // passwordField를 panel에 추가

        panel.add(new JLabel("이름:")); // '이름:' 글자 추가
        panel.add(nameField); // nameField를 panel에 추가
        
        // 역할 선택 항목 추가
        panel.add(new JLabel("역할:")); // '역할:' 글자 추가
        panel.add(roleBox); // roleBox를 panel에 추가

        // 팀원 정보 입력창 표시
        // 흐름 [팀원 2] 입력창을 띄우고 값을 확인
        int result = JOptionPane.showConfirmDialog( // 입력창 띄우기
                this, // 이 창 가운데
                panel, // 입력칸 패널
                "팀원 등록", // 제목
                JOptionPane.OK_CANCEL_OPTION // 확인/취소 버튼
        );

        // 취소 버튼을 누르면 메서드 종료
        if (result != JOptionPane.OK_OPTION) { // 확인이 아니면
            return; // 끝냄
        }

        // 입력창에서 입력한 값 가져오기
        String loginId = loginIdField.getText().trim(); // 아이디
        String password = new String(passwordField.getPassword()); // 비밀번호 (char 배열 → 문자열)
        String name = nameField.getText().trim(); // 이름
        String role = (String) roleBox.getSelectedItem(); // 고른 역할 (Object → String 형변환)

        // 필수 입력 항목이 비어 있는지 확인
        if (loginId.isEmpty() || password.isEmpty() // 하나라도 비었으면
                || name.isEmpty()) { // (이름도 확인)

            JOptionPane.showMessageDialog(this, "모든 항목을 입력하세요."); // 안내
            return; // 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작

            // DAO를 호출하여 DB에 팀원 등록
            // 흐름 [팀원 3] DB 등록 → MemberDAO.insertMember()로 이동
            MemberDAO.insertMember( // DB에 팀원 등록
                    conn, teamId, loginId, // 연결, 팀, 아이디
                    password, name, role // 비밀번호, 이름, 역할
            );

            // 등록 성공 메시지 표시
            JOptionPane.showMessageDialog(this, "팀원 등록 성공!"); // 성공 안내

            // 팀원 목록 새로고침
            // 흐름 [팀원 5] 표 다시 채우기 → MemberDAO.loadMembers()
            MemberDAO.loadMembers(conn, tableModel, teamId); // 표 다시 채우기

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴

            // 등록 중 오류가 발생하면 오류 메시지 표시
            JOptionPane.showMessageDialog( // 실패 안내 팝업
                    this, // 이 창 가운데
                    "팀원 등록 실패: " + e.getMessage() // 오류 내용
            );
        }
    }

    // 선택한 팀원의 정보를 수정하는 메서드
    private void updateMember() { // 팀원 수정 메서드

        // 표에서 선택한 행 번호 가져오기
        int selectedRow = memberTable.getSelectedRow(); // 선택한 줄 번호

        // 선택한 팀원이 없으면 안내 메시지 표시
        if (selectedRow == -1) { // 선택이 없으면
            JOptionPane.showMessageDialog(this, "수정할 팀원을 선택하세요."); // 안내
            return; // 끝냄
        }

        // 표에서 선택한 팀원의 회원 번호 가져오기
        int userId = Integer.parseInt( // 회원 번호를 정수로
        	    tableModel.getValueAt(selectedRow, 0).toString() // 0번 칸 값
        	);

        // 기존 이름, 학번, 역할 가져오기
        String oldName = tableModel.getValueAt(selectedRow, 2).toString(); // 기존 이름 (2번 칸)
        String oldStudentNo = tableModel.getValueAt(selectedRow, 3).toString(); // 기존 학번 (3번 칸)
        String oldRole = tableModel.getValueAt(selectedRow, 4).toString(); // 기존 역할 (4번 칸)

        // 기존 정보를 입력창에 표시할 텍스트 필드 생성
        JTextField nameField = new JTextField(oldName); // 이름 입력칸 (기존 값)
        JTextField studentNoField = new JTextField(oldStudentNo); // 학번 입력칸 (기존 값, 화면엔 안 넣음)

        // 역할 선택 상자 생성
        String[] roles = {"조원", "부조장", "팀장"}; // 역할 목록
        JComboBox<String> roleBox = new JComboBox<>(roles); // 역할 선택 상자

        // 기존 역할을 선택된 값으로 설정
        roleBox.setSelectedItem(oldRole); // 기존 역할 선택

        // 입력 항목을 배치할 패널 생성
        JPanel panel = new JPanel(new GridLayout(3, 2, 5, 5)); // 3줄 2칸 격자 패널

        // 이름 입력 항목 추가
        panel.add(new JLabel("이름:")); // '이름:' 글자 추가
        panel.add(nameField); // nameField를 panel에 추가

        // 역할 선택 항목 추가
        panel.add(new JLabel("역할:")); // '역할:' 글자 추가
        panel.add(roleBox); // roleBox를 panel에 추가

        // 수정 입력창 표시
        int result = JOptionPane.showConfirmDialog( // 입력창 띄우기
                this, // 이 창 가운데
                panel, // 입력칸 패널
                "팀원 정보 수정", // 제목
                JOptionPane.OK_CANCEL_OPTION // 확인/취소 버튼
        );

        // 취소 버튼을 누르면 종료
        if (result != JOptionPane.OK_OPTION) { // 확인이 아니면
            return; // 끝냄
        }

        // 수정한 정보 가져오기
        String name = nameField.getText().trim(); // 고친 이름
        String role = (String) roleBox.getSelectedItem(); // 고른 역할
        String studentNo = studentNoField.getText().trim(); // 학번

        // 필수 항목이 비어 있는지 확인
        if (name.isEmpty() || studentNo.isEmpty()) { // 비었으면
            JOptionPane.showMessageDialog(this, "모든 항목을 입력하세요."); // 안내
            return; // 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작

            // DAO를 호출하여 DB 정보 수정
            MemberDAO.updateMember( // DB에 수정 저장
                    conn, teamId, userId, // 연결, 팀, 회원 번호
                    name, studentNo, role // 이름, 학번, 역할
            );

            // 수정 성공 메시지 표시
            JOptionPane.showMessageDialog(this, "팀원 정보 수정 성공!"); // 성공 안내

            // 팀원 목록 새로고침
            MemberDAO.loadMembers(conn, tableModel, teamId); // 표 다시 채우기

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴

            // 수정 중 오류 발생 시 메시지 표시
            JOptionPane.showMessageDialog( // 실패 안내 팝업
                    this, // 이 창 가운데
                    "팀원 수정 실패: " + e.getMessage() // 오류 내용
            );
        }
    }
 // 팀원 삭제 기능
    private void deleteMember() { // 팀원 삭제 메서드

        // 선택한 행 확인
        int selectedRow = memberTable.getSelectedRow(); // 선택한 줄 번호

        // 선택한 팀원이 없으면 안내
        if (selectedRow == -1) { // 선택이 없으면
            JOptionPane.showMessageDialog(this, "삭제할 팀원을 선택하세요."); // 안내
            return; // 끝냄
        }

        // 선택한 팀원의 회원 번호 가져오기
        int userId = Integer.parseInt( // 회원 번호를 정수로
        	    tableModel.getValueAt(selectedRow, 0).toString() // 0번 칸 값
        	);

        // 삭제 여부 확인
        int result = JOptionPane.showConfirmDialog( // 정말 삭제할지 묻기
            this, // 이 창 가운데
            "선택한 팀원을 삭제하시겠습니까?", // 안내 글자
            "팀원 삭제", // 제목
            JOptionPane.YES_NO_OPTION // 예/아니오 버튼
        );

        // 아니오를 누르면 종료
        if (result != JOptionPane.YES_OPTION) { // 예가 아니면
            return; // 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작
            // DB에서 팀원 삭제
            MemberDAO.deleteMember(conn, teamId, userId); // DB에서 팀 소속 삭제

            // 삭제 완료 안내
            JOptionPane.showMessageDialog(this, "팀원이 삭제되었습니다."); // 삭제 안내

            // 팀원 목록 새로고침
            MemberDAO.loadMembers(conn, tableModel, teamId); // 표 다시 채우기

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "삭제 오류: " + e.getMessage()); // 실패 안내
        }
    }

    // ===== 내 정보 · 비밀번호 변경 (로그인·팀원 담당) =====
    // [내 정보] 버튼을 눌렀을 때 실행되는 메서드
    private void openMyInfo() { // 내 정보 창 열기 메서드

        // 내 정보 창을 띄우고, 이름이 바뀌었으면 true가 돌아온다
        // 흐름 [내 정보 1] MyInfoDialog.open()으로 이동
        boolean changed = MyInfoDialog.open(this, conn); // 내 정보 창 열기

        if (changed) { // 정보가 바뀌었으면
            try { // 오류가 날 수 있는 코드 시작
                // 팀원 표에 보이는 내 이름도 새 이름으로 바뀌도록 표를 다시 채운다
                MemberDAO.loadMembers(conn, tableModel, teamId); // 표 다시 채우기
            } catch (SQLException e) { // DB 오류가 나면 여기로 옴
                JOptionPane.showMessageDialog(this, "팀원 목록 새로고침 실패: " + e.getMessage()); // 실패 안내
            }
        }
    }
}

