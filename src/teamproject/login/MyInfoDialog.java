package teamproject.login;//이 파일이 속한 패키지

import java.awt.Component;//java.desktop 모듈 - 팝업을 띄울 기준 화면
import java.awt.GridLayout;//java.desktop 모듈 - 격자(행·열) 배치
import java.sql.Connection;//java.sql 모듈 - DB 연결
import java.sql.SQLException;//java.sql 모듈 - DB 오류
import java.util.Arrays;//java.base 모듈 - 비밀번호 배열을 지움

import javax.swing.JLabel;//java.desktop 모듈 - 글자 표시
import javax.swing.JOptionPane;//java.desktop 모듈 - 팝업, 확인/취소 창
import javax.swing.JPanel;//java.desktop 모듈 - 입력칸을 담는 판
import javax.swing.JPasswordField;//java.desktop 모듈 - 비밀번호 입력칸(글자 가림)
import javax.swing.JTextField;//java.desktop 모듈 - 한 줄 입력칸

import teamproject.common.LoginUser;//팀 코드(DB·공통 담당) - 로그인한 사람 정보

//내 정보 · 비밀번호 변경 창: 로그인한 본인이 이름과 비밀번호를 바꿈
//무엇을 바꾸든 현재 비밀번호가 맞아야 저장됨, 팀원 관리 탭의 [내 정보] 버튼으로 열림
public class MyInfoDialog {//내 정보 창 클래스 (상속 없음, JOptionPane으로 띄움)

    private static final int MAX_NAME = 30;//이름 최대 30자 (DB 칸 크기와 같게)
    private static final int MIN_PASSWORD = 4;//새 비밀번호 최소 4자
    private static final int MAX_PASSWORD = 100;//새 비밀번호 최대 100자

    public static boolean open(Component parent, Connection conn) {//창 열기: 바뀌면 true, 아니면 false

        int userId = LoginUser.getUserId();//지금 로그인한 사람 번호

        if (userId == 0) {//0이면 로그인 안 한 상태
            JOptionPane.showMessageDialog(parent, "로그인한 사용자 정보가 없습니다.");//안내
            return false;//끝냄
        }

        //① 지금 내 정보 불러오기
        String[] info;//{아이디, 이름, 학번}을 담을 배열
        try {//DB 오류가 날 수 있는 코드 시작
            info = UserDAO.findMyInfo(conn, userId);//DB에서 내 정보 가져오기
        } catch (SQLException e) {//DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(parent, "내 정보 조회 실패: " + e.getMessage());//오류 팝업
            return false;//끝냄
        }
        if (info == null) {//DB에 내 정보가 없으면
            JOptionPane.showMessageDialog(parent, "사용자 정보를 찾을 수 없습니다.");//안내
            return false;//끝냄
        }

        //② 입력칸 만들기
        JTextField idField = new JTextField(info[0]);//아이디 칸 (배열 0번 = 아이디)
        idField.setEditable(false);//수정 못 하게 막음 (보기만)
        JTextField studentNoField = new JTextField(info[2]);//학번 칸 (배열 2번 = 학번)
        studentNoField.setEditable(false);//수정 못 하게 막음 (보기만)
        JTextField nameField = new JTextField(info[1]);//이름 칸 (배열 1번 = 이름), 수정 가능

        JPasswordField currentPwField = new JPasswordField();//현재 비밀번호 칸 (필수)
        JPasswordField newPwField = new JPasswordField();//새 비밀번호 칸 (비우면 안 바꿈)
        JPasswordField confirmPwField = new JPasswordField();//새 비밀번호 확인 칸

        JPanel panel = new JPanel(new GridLayout(7, 2, 5, 5));//7줄 2칸 격자 판 (칸 사이 간격 5)

        //판에 넣은 순서대로 2개씩 한 줄을 채움
        panel.add(new JLabel("아이디(학번):"));//1줄 왼쪽: 글자
        panel.add(idField);//1줄 오른쪽: 아이디 칸
        panel.add(new JLabel("학번:"));//2줄 왼쪽: 글자
        panel.add(studentNoField);//2줄 오른쪽: 학번 칸
        panel.add(new JLabel("이름:"));//3줄 왼쪽: 글자
        panel.add(nameField);//3줄 오른쪽: 이름 칸
        panel.add(new JLabel("현재 비밀번호 (필수):"));//4줄 왼쪽: 글자
        panel.add(currentPwField);//4줄 오른쪽: 현재 비밀번호 칸
        panel.add(new JLabel("새 비밀번호:"));//5줄 왼쪽: 글자
        panel.add(newPwField);//5줄 오른쪽: 새 비밀번호 칸
        panel.add(new JLabel("새 비밀번호 확인:"));//6줄 왼쪽: 글자
        panel.add(confirmPwField);//6줄 오른쪽: 확인 칸
        panel.add(new JLabel("※ 비밀번호를 안 바꾸려면"));//7줄 왼쪽: 안내 글자
        panel.add(new JLabel("새 비밀번호 칸을 비워 두세요."));//7줄 오른쪽: 안내 글자

        //③ 창 띄우기 (버튼을 누를 때까지 여기서 기다림)
        int result = JOptionPane.showConfirmDialog(//확인/취소 창 띄우고 누른 버튼 번호 받기
                parent,//팀원 관리 화면 가운데에
                panel,//위에서 만든 판을 넣어서
                "내 정보 · 비밀번호 변경",//창 제목
                JOptionPane.OK_CANCEL_OPTION//확인/취소 버튼
        );

        if (result != JOptionPane.OK_OPTION) {//확인을 안 눌렀으면 (취소, X)
            return false;//끝냄
        }

        //④ 입력값 꺼내기
        String newName = nameField.getText().trim();//이름 (앞뒤 공백 제거)
        String currentPw = toText(currentPwField);//현재 비밀번호 (꺼내고 배열 지움)
        String newPw = toText(newPwField);//새 비밀번호
        String confirmPw = toText(confirmPwField);//새 비밀번호 확인

        //⑤ 입력값 검사 (DB에 가기 전에 막음)
        if (newName.isEmpty()) {//이름이 비었으면
            JOptionPane.showMessageDialog(parent, "이름을 입력하세요.");//안내
            return false;//끝냄
        }
        if (newName.length() > MAX_NAME) {//이름이 30자보다 길면
            JOptionPane.showMessageDialog(parent, "이름은 " + MAX_NAME + "자 이하로 입력하세요.");//안내
            return false;//끝냄
        }
        if (currentPw.isEmpty()) {//현재 비밀번호를 안 썼으면
            JOptionPane.showMessageDialog(parent, "현재 비밀번호를 입력하세요.");//안내
            return false;//끝냄
        }

        boolean changePassword = !newPw.isEmpty() || !confirmPw.isEmpty();//새 비밀번호 칸 중 하나라도 썼으면 true (비밀번호도 바꿈)
        if (changePassword) {//비밀번호를 바꾸는 경우에만 검사
            if (!newPw.equals(confirmPw)) {//새 비밀번호와 확인이 다르면 (글자 비교는 equals)
                JOptionPane.showMessageDialog(parent, "새 비밀번호와 확인이 일치하지 않습니다.");//안내
                return false;//끝냄
            }
            if (newPw.length() < MIN_PASSWORD || newPw.length() > MAX_PASSWORD) {//4자 미만이거나 100자 초과면
                JOptionPane.showMessageDialog(parent,//안내 팝업
                        "새 비밀번호는 " + MIN_PASSWORD + "자 이상 " + MAX_PASSWORD + "자 이하로 입력하세요.");//안내 글자
                return false;//끝냄
            }
            if (newPw.equals(currentPw)) {//새 비밀번호가 지금 거랑 같으면
                JOptionPane.showMessageDialog(parent, "새 비밀번호가 현재 비밀번호와 같습니다.");//안내
                return false;//끝냄
            }
        }

        if (!changePassword && newName.equals(info[1])) {//비밀번호도 안 바꾸고 이름도 예전 그대로면
            JOptionPane.showMessageDialog(parent, "바뀐 내용이 없습니다.");//안내
            return false;//DB에 가지 않고 끝냄
        }

        //⑥ DB에 저장
        try {//DB 오류가 날 수 있는 코드 시작
            boolean success = UserDAO.updateMyInfo(//DB에 저장 요청
                    conn, userId, currentPw,//연결, 내 번호, 현재 비밀번호
                    newName, changePassword ? newPw : null);//새 이름, 새 비밀번호 (삼항 연산자: 안 바꾸면 null)

            if (!success) {//false = 바뀐 줄이 0개 = 현재 비밀번호가 틀림
                JOptionPane.showMessageDialog(parent,//실패 팝업
                        "현재 비밀번호가 틀렸습니다.",//실패 안내 글자
                        "변경 실패", JOptionPane.ERROR_MESSAGE);//제목과 오류 아이콘
                return false;//끝냄
            }

            LoginUser.login(userId, newName);//프로그램이 기억하는 내 이름도 새 이름으로 바꿈

            JOptionPane.showMessageDialog(parent,//성공 팝업
                    changePassword ? "이름과 비밀번호가 변경되었습니다." : "이름이 변경되었습니다.");//무엇이 바뀌었는지 안내
            return true;//바뀌었다고 알림 (팀원 관리 화면이 표를 새로고침)

        } catch (SQLException e) {//DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(parent, "내 정보 변경 실패: " + e.getMessage());//오류 팝업
            return false;//끝냄
        }
    }

    private static String toText(JPasswordField field) {//비밀번호 칸 → 문자열 (같은 작업을 3번 해서 메서드로 뺌)
        char[] chars = field.getPassword();//비밀번호를 char 배열로 꺼냄
        String text = new String(chars);//문자열로 변환
        Arrays.fill(chars, '\0');//보안을 위해 배열을 지움
        return text;//문자열 반환
    }
}
