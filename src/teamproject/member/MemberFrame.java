package teamproject.member;//이 파일이 속한 패키지

import javax.swing.JFrame;//java.desktop 모듈 - 창
import javax.swing.JTable;//java.desktop 모듈 - 표 화면
import javax.swing.JScrollPane;//java.desktop 모듈 - 스크롤 영역
import javax.swing.table.DefaultTableModel;//java.desktop 모듈 - 표 데이터

import java.sql.Connection;//java.sql 모듈 - DB 연결
import java.sql.SQLException;//java.sql 모듈 - DB 오류

import javax.swing.JButton;//java.desktop 모듈 - 버튼
import javax.swing.JOptionPane;//java.desktop 모듈 - 팝업, 확인/취소 창
import javax.swing.JPanel;//java.desktop 모듈 - 부품을 담는 판
import javax.swing.JTextField;//java.desktop 모듈 - 한 줄 입력칸
import javax.swing.JPasswordField;//java.desktop 모듈 - 비밀번호 입력칸(글자 가림)
import javax.swing.JLabel;//java.desktop 모듈 - 글자 표시
import javax.swing.JComboBox;//java.desktop 모듈 - 선택 상자
import java.awt.BorderLayout;//java.desktop 모듈 - 위·아래·좌·우·가운데 배치
import java.awt.GridLayout;//java.desktop 모듈 - 격자(행·열) 배치
import java.awt.FlowLayout;//java.desktop 모듈 - 한 줄로 차례대로 배치

import teamproject.login.MyInfoDialog;//같은 담당(login 패키지) - 내 정보 창

public class MemberFrame extends JFrame {//팀원 관리 화면 (JFrame을 상속, MainFrame이 안쪽만 꺼내 탭에 붙임)
	
	private Connection conn;//DB 연결

	private int teamId;//팀 번호

	private JButton addButton;//팀원 추가 버튼
	private JButton updateButton;//팀원 수정 버튼
	private JButton deleteButton;//팀원 삭제 버튼

    private JTable memberTable;//팀원 표 화면

    private DefaultTableModel tableModel;//표에 들어갈 데이터 (JTable은 껍데기, 이건 내용)

    public MemberFrame(Connection conn, int teamId) throws SQLException {//팀원 관리 화면 생성자
    	
    	this.conn = conn;//받은 DB 연결를 필드에 저장
    	this.teamId = teamId;//받은 팀 번호를 필드에 저장

        //창 설정
        setTitle("팀프로젝트 팀원 관리");//창 제목

        setSize(800, 500);//창 크기 800x500

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);//X를 누르면 이 창만 닫힘

        setLocationRelativeTo(null);//창을 화면 가운데에 배치

        //표 만들기
        String[] columns = {//표의 열 이름
            "회원 번호", "아이디", "이름",//열 1~3
            "학번", "역할", "가입일"//열 4~6
        };

        tableModel = new DefaultTableModel(columns, 0);//표 데이터 생성 (처음엔 0줄)

        memberTable = new JTable(tableModel);//표 화면 생성
        memberTable.setDefaultEditor(Object.class, null);//표 칸을 직접 고치지 못하게 편집기 제거

        JScrollPane scrollPane = new JScrollPane(memberTable);//표를 스크롤 영역에 넣음

        //버튼 만들고 할 일 연결 (e -> ... 는 람다식: 누르면 오른쪽 메서드 실행)
        addButton = new JButton("팀원 등록");//등록 버튼

        addButton.addActionListener(e -> registerMember());//누르면 registerMember() (람다식)

        add(scrollPane, BorderLayout.CENTER);//표는 가운데 (BorderLayout.CENTER)

        JPanel buttonPanel = new JPanel(new FlowLayout());//버튼 판 (FlowLayout: 한 줄로 차례대로)

        updateButton = new JButton("팀원 수정");//수정 버튼

        updateButton.addActionListener(e -> updateMember());//누르면 updateMember() (람다식)
        
        deleteButton = new JButton("팀원 삭제");//삭제 버튼

        deleteButton.addActionListener(e -> deleteMember());//누르면 deleteMember() (람다식)

        buttonPanel.add(addButton);//addButton를 buttonPanel에 추가
        buttonPanel.add(updateButton);//updateButton를 buttonPanel에 추가
        buttonPanel.add(deleteButton);//deleteButton를 buttonPanel에 추가

        JButton myInfoButton = new JButton("내 정보");//내 정보 버튼
        myInfoButton.addActionListener(e -> openMyInfo());//누르면 openMyInfo() (람다식)
        buttonPanel.add(myInfoButton);//myInfoButton를 buttonPanel에 추가

        add(buttonPanel, BorderLayout.SOUTH);//버튼 판은 아래쪽 (BorderLayout.SOUTH)

        MemberDAO.loadMembers(conn, tableModel, teamId);//DB에서 팀원 목록을 읽어 처음 표 채우기
    }

    //[팀원 등록] 버튼: 입력창 → 빈칸 검사 → DB 저장 → 표 새로고침
    private void registerMember() {//팀원 등록 메서드

        JTextField loginIdField = new JTextField();//아이디 입력칸
        JPasswordField passwordField = new JPasswordField();//비밀번호 입력칸
        JTextField nameField = new JTextField();//이름 입력칸

        String[] roles = {"조원", "부조장", "팀장"};//역할 목록
        JComboBox<String> roleBox = new JComboBox<>(roles);//역할 선택 상자

        JPanel panel = new JPanel(new GridLayout(4, 2, 5, 5));//4줄 2칸 격자 패널

        panel.add(new JLabel("아이디(학번):"));//'아이디(학번):' 글자 추가
        panel.add(loginIdField);//loginIdField를 panel에 추가

        panel.add(new JLabel("비밀번호:"));//'비밀번호:' 글자 추가
        panel.add(passwordField);//passwordField를 panel에 추가

        panel.add(new JLabel("이름:"));//'이름:' 글자 추가
        panel.add(nameField);//nameField를 panel에 추가
        
        panel.add(new JLabel("역할:"));//'역할:' 글자 추가
        panel.add(roleBox);//roleBox를 panel에 추가

        //판을 JOptionPane에 넣으면 확인/취소 버튼이 붙은 입력창이 됨
        int result = JOptionPane.showConfirmDialog(//입력창 띄우기
                this,//이 창 가운데
                panel,//입력칸 패널
                "팀원 등록",//제목
                JOptionPane.OK_CANCEL_OPTION//확인/취소 버튼
        );

        if (result != JOptionPane.OK_OPTION) {//확인이 아니면
            return;//끝냄
        }

        //입력값 꺼내기
        String loginId = loginIdField.getText().trim();//아이디
        String password = new String(passwordField.getPassword());//비밀번호 (char 배열 → 문자열)
        String name = nameField.getText().trim();//이름
        String role = (String) roleBox.getSelectedItem();//고른 역할 (Object → String 형변환)

        //빈칸 검사
        if (loginId.isEmpty() || password.isEmpty()//하나라도 비었으면
                || name.isEmpty()) {//(이름도 확인)

            JOptionPane.showMessageDialog(this, "모든 항목을 입력하세요.");//안내
            return;//끝냄
        }

        try {//오류가 날 수 있는 코드 시작

            MemberDAO.insertMember(//DB에 팀원 등록
                    conn, teamId, loginId,//연결, 팀, 아이디
                    password, name, role//비밀번호, 이름, 역할
            );

            JOptionPane.showMessageDialog(this, "팀원 등록 성공!");//성공 안내

            MemberDAO.loadMembers(conn, tableModel, teamId);//표 다시 채우기

        } catch (SQLException e) {//DB 오류가 나면 여기로 옴

            JOptionPane.showMessageDialog(//실패 안내 팝업
                    this,//이 창 가운데
                    "팀원 등록 실패: " + e.getMessage()//오류 내용
            );
        }
    }

    //[팀원 수정] 버튼: 표에서 고른 줄 → 기존 값을 채운 입력창 → DB 저장 → 표 새로고침
    private void updateMember() {//팀원 수정 메서드

        int selectedRow = memberTable.getSelectedRow();//선택한 줄 번호 (선택 안 하면 -1)

        if (selectedRow == -1) {//선택이 없으면
            JOptionPane.showMessageDialog(this, "수정할 팀원을 선택하세요.");//안내
            return;//끝냄
        }

        int userId = Integer.parseInt(//회원 번호를 정수로
        	    tableModel.getValueAt(selectedRow, 0).toString()//0번 칸 값
        	);

        String oldName = tableModel.getValueAt(selectedRow, 2).toString();//기존 이름 (2번 칸)
        String oldStudentNo = tableModel.getValueAt(selectedRow, 3).toString();//기존 학번 (3번 칸)
        String oldRole = tableModel.getValueAt(selectedRow, 4).toString();//기존 역할 (4번 칸)

        JTextField nameField = new JTextField(oldName);//이름 입력칸 (기존 값)
        JTextField studentNoField = new JTextField(oldStudentNo);//학번 칸 (판에 안 넣어서 화면엔 안 보임, 기존 값 그대로 저장됨)

        String[] roles = {"조원", "부조장", "팀장"};//역할 목록
        JComboBox<String> roleBox = new JComboBox<>(roles);//역할 선택 상자

        roleBox.setSelectedItem(oldRole);//기존 역할 선택

        JPanel panel = new JPanel(new GridLayout(3, 2, 5, 5));//3줄 2칸 격자 패널

        panel.add(new JLabel("이름:"));//'이름:' 글자 추가
        panel.add(nameField);//nameField를 panel에 추가

        panel.add(new JLabel("역할:"));//'역할:' 글자 추가
        panel.add(roleBox);//roleBox를 panel에 추가

        int result = JOptionPane.showConfirmDialog(//입력창 띄우기
                this,//이 창 가운데
                panel,//입력칸 패널
                "팀원 정보 수정",//제목
                JOptionPane.OK_CANCEL_OPTION//확인/취소 버튼
        );

        if (result != JOptionPane.OK_OPTION) {//확인이 아니면
            return;//끝냄
        }

        String name = nameField.getText().trim();//고친 이름
        String role = (String) roleBox.getSelectedItem();//고른 역할
        String studentNo = studentNoField.getText().trim();//학번

        if (name.isEmpty() || studentNo.isEmpty()) {//비었으면
            JOptionPane.showMessageDialog(this, "모든 항목을 입력하세요.");//안내
            return;//끝냄
        }

        try {//오류가 날 수 있는 코드 시작

            MemberDAO.updateMember(//DB에 수정 저장
                    conn, teamId, userId,//연결, 팀, 회원 번호
                    name, studentNo, role//이름, 학번, 역할
            );

            JOptionPane.showMessageDialog(this, "팀원 정보 수정 성공!");//성공 안내

            MemberDAO.loadMembers(conn, tableModel, teamId);//표 다시 채우기

        } catch (SQLException e) {//DB 오류가 나면 여기로 옴

            JOptionPane.showMessageDialog(//실패 안내 팝업
                    this,//이 창 가운데
                    "팀원 수정 실패: " + e.getMessage()//오류 내용
            );
        }
    }
    //[팀원 삭제] 버튼: 표에서 고른 줄 → 예/아니오 확인 → 팀 소속 삭제 → 표 새로고침
    private void deleteMember() {//팀원 삭제 메서드

        int selectedRow = memberTable.getSelectedRow();//선택한 줄 번호

        if (selectedRow == -1) {//선택이 없으면
            JOptionPane.showMessageDialog(this, "삭제할 팀원을 선택하세요.");//안내
            return;//끝냄
        }

        int userId = Integer.parseInt(//회원 번호를 정수로
        	    tableModel.getValueAt(selectedRow, 0).toString()//0번 칸 값
        	);

        int result = JOptionPane.showConfirmDialog(//정말 삭제할지 묻기
            this,//이 창 가운데
            "선택한 팀원을 삭제하시겠습니까?",//안내 글자
            "팀원 삭제",//제목
            JOptionPane.YES_NO_OPTION//예/아니오 버튼
        );

        if (result != JOptionPane.YES_OPTION) {//예가 아니면
            return;//끝냄
        }

        try {//오류가 날 수 있는 코드 시작
            MemberDAO.deleteMember(conn, teamId, userId);//DB에서 팀 소속 삭제

            JOptionPane.showMessageDialog(this, "팀원이 삭제되었습니다.");//삭제 안내

            MemberDAO.loadMembers(conn, tableModel, teamId);//표 다시 채우기

        } catch (SQLException e) {//DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "삭제 오류: " + e.getMessage());//실패 안내
        }
    }

    //[내 정보] 버튼: 내 정보 창을 열고, 바뀌었으면 표 새로고침
    private void openMyInfo() {//내 정보 창 열기 메서드

        boolean changed = MyInfoDialog.open(this, conn);//내 정보 창 열기 (바뀌면 true)

        if (changed) {//정보가 바뀌었으면
            try {//오류가 날 수 있는 코드 시작
                MemberDAO.loadMembers(conn, tableModel, teamId);//표 다시 채우기
            } catch (SQLException e) {//DB 오류가 나면 여기로 옴
                JOptionPane.showMessageDialog(this, "팀원 목록 새로고침 실패: " + e.getMessage());//실패 안내
            }
        }
    }
}

