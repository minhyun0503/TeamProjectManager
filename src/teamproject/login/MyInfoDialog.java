package teamproject.login;//이 파일이 속한 패키지

import java.awt.Component;//Component: 창·패널 같은 화면 부품의 부모 클래스
import java.awt.GridLayout;//GridLayout: 격자(행·열) 배치
import java.sql.Connection;//Connection: DB 연결 객체
import java.sql.SQLException;//SQLException: DB 관련 오류
import java.util.Arrays;//Arrays: 배열 도구

import javax.swing.JLabel;//JLabel: 글자 표시
import javax.swing.JOptionPane;//JOptionPane: 팝업 창
import javax.swing.JPanel;//JPanel: 부품을 담는 판
import javax.swing.JPasswordField;//JPasswordField: 비밀번호 입력칸(글자 가림)
import javax.swing.JTextField;//JTextField: 한 줄 입력칸

import teamproject.common.LoginUser;//DB·공통 담당 LoginUser 클래스를 쓰려고 가져옴

public class MyInfoDialog {//내 정보 창을 띄우는 클래스

    private static final int MAX_NAME = 30;//이름 최대 글자 수
    private static final int MIN_PASSWORD = 4;//새 비밀번호 최소 글자 수
    private static final int MAX_PASSWORD = 100;//새 비밀번호 최대 글자 수

    // 흐름 [내 정보 1] 팀원 관리 화면의 [내 정보] 버튼 → 여기
    public static boolean open(Component parent, Connection conn) {//내 정보 창 열기 메서드

        int userId = LoginUser.getUserId();//로그인한 사람 번호 (LoginFrame에서 저장해 둔 값)

        if (userId == 0) {//로그인 전이면
            JOptionPane.showMessageDialog(parent, "로그인한 사용자 정보가 없습니다.");//안내
            return false;//끝냄
        }

        String[] info;//{아이디, 이름, 학번}을 담을 배열
        try {//오류가 날 수 있는 코드 시작
            info = UserDAO.findMyInfo(conn, userId);//UserDAO.findMyInfo(): 내 정보 조회
        } catch (SQLException e) {//DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(parent, "내 정보 조회 실패: " + e.getMessage());//실패 안내
            return false;//끝냄
        }
        if (info == null) {//사용자를 못 찾았으면
            JOptionPane.showMessageDialog(parent, "사용자 정보를 찾을 수 없습니다.");//안내
            return false;//끝냄
        }

        JTextField idField = new JTextField(info[0]);//아이디 칸 (배열 0번 = 아이디)
        idField.setEditable(false);//아이디는 고칠 수 없게 막음
        JTextField studentNoField = new JTextField(info[2]);//학번 칸 (배열 2번 = 학번)
        studentNoField.setEditable(false);//학번은 팀원 관리에서 다루므로 여기선 보기만
        JTextField nameField = new JTextField(info[1]);//이름 칸 (배열 1번 = 이름, 기존 값)

        JPasswordField currentPwField = new JPasswordField();//현재 비밀번호 칸 (필수)
        JPasswordField newPwField = new JPasswordField();//새 비밀번호 칸 (비우면 안 바꿈)
        JPasswordField confirmPwField = new JPasswordField();//새 비밀번호 확인 칸

        JPanel panel = new JPanel(new GridLayout(7, 2, 5, 5));//7줄 2칸 격자 패널

        panel.add(new JLabel("아이디(학번):"));//'아이디(학번):' 글자 추가
        panel.add(idField);//idField를 panel에 추가
        panel.add(new JLabel("학번:"));//'학번:' 글자 추가
        panel.add(studentNoField);//studentNoField를 panel에 추가
        panel.add(new JLabel("이름:"));//'이름:' 글자 추가
        panel.add(nameField);//nameField를 panel에 추가
        panel.add(new JLabel("현재 비밀번호 (필수):"));//'현재 비밀번호' 글자 추가
        panel.add(currentPwField);//currentPwField를 panel에 추가
        panel.add(new JLabel("새 비밀번호:"));//'새 비밀번호' 글자 추가
        panel.add(newPwField);//newPwField를 panel에 추가
        panel.add(new JLabel("새 비밀번호 확인:"));//'새 비밀번호 확인' 글자 추가
        panel.add(confirmPwField);//confirmPwField를 panel에 추가
        panel.add(new JLabel("※ 비밀번호를 안 바꾸려면"));//안내 글자 (왼쪽 칸)
        panel.add(new JLabel("새 비밀번호 칸을 비워 두세요."));//안내 글자 (오른쪽 칸)

        int result = JOptionPane.showConfirmDialog(//입력창 띄우기
                parent,//기준 화면 가운데
                panel,//입력칸 패널
                "내 정보 · 비밀번호 변경",//제목
                JOptionPane.OK_CANCEL_OPTION//확인/취소 버튼
        );

        if (result != JOptionPane.OK_OPTION) {//확인이 아니면
            return false;//끝냄
        }

        String newName = nameField.getText().trim();//새 이름 (앞뒤 공백 제거)
        String currentPw = toText(currentPwField);//현재 비밀번호
        String newPw = toText(newPwField);//새 비밀번호
        String confirmPw = toText(confirmPwField);//새 비밀번호 확인

        if (newName.isEmpty()) {//이름이 비었으면
            JOptionPane.showMessageDialog(parent, "이름을 입력하세요.");//안내
            return false;//끝냄
        }
        if (newName.length() > MAX_NAME) {//이름이 너무 길면
            JOptionPane.showMessageDialog(parent, "이름은 " + MAX_NAME + "자 이하로 입력하세요.");//안내
            return false;//끝냄
        }
        if (currentPw.isEmpty()) {//현재 비밀번호를 안 넣었으면
            JOptionPane.showMessageDialog(parent, "현재 비밀번호를 입력하세요.");//안내
            return false;//끝냄
        }

        boolean changePassword = !newPw.isEmpty() || !confirmPw.isEmpty();//새 비밀번호 칸 중 하나라도 썼으면 비밀번호도 바꾼다
        if (changePassword) {//비밀번호를 바꾸는 경우에만 검사
            if (!newPw.equals(confirmPw)) {//새 비밀번호와 확인이 다르면 (문자열 비교는 equals 사용)
                JOptionPane.showMessageDialog(parent, "새 비밀번호와 확인이 일치하지 않습니다.");//안내
                return false;//끝냄
            }
            if (newPw.length() < MIN_PASSWORD || newPw.length() > MAX_PASSWORD) {//길이가 범위를 벗어나면
                JOptionPane.showMessageDialog(parent,//안내 팝업
                        "새 비밀번호는 " + MIN_PASSWORD + "자 이상 " + MAX_PASSWORD + "자 이하로 입력하세요.");//안내 글자
                return false;//끝냄
            }
            if (newPw.equals(currentPw)) {//새 비밀번호가 지금과 같으면
                JOptionPane.showMessageDialog(parent, "새 비밀번호가 현재 비밀번호와 같습니다.");//안내
                return false;//끝냄
            }
        }

        if (!changePassword && newName.equals(info[1])) {//비밀번호도 안 바꾸고 이름도 그대로면
            JOptionPane.showMessageDialog(parent, "바뀐 내용이 없습니다.");//안내
            return false;//끝냄
        }

        try {//오류가 날 수 있는 코드 시작
            // 흐름 [내 정보 3] 저장 → UserDAO.updateMyInfo()로 이동
            boolean success = UserDAO.updateMyInfo(//DB에 수정 저장
                    conn, userId, currentPw,//연결, 사용자 번호, 현재 비밀번호
                    newName, changePassword ? newPw : null);//새 이름, 새 비밀번호(안 바꾸면 null)

            if (!success) {//바뀐 줄이 0개면 현재 비밀번호가 틀린 것
                JOptionPane.showMessageDialog(parent,//실패 팝업
                        "현재 비밀번호가 틀렸습니다.",//실패 안내 글자
                        "변경 실패", JOptionPane.ERROR_MESSAGE);//제목과 오류 아이콘
                return false;//끝냄
            }

            LoginUser.login(userId, newName);//LoginUser.login(): 번호·이름 다시 저장

            JOptionPane.showMessageDialog(parent,//성공 팝업
                    changePassword ? "이름과 비밀번호가 변경되었습니다." : "이름이 변경되었습니다.");//무엇이 바뀌었는지 안내
            return true;//바뀌었음을 알림 (부른 쪽에서 표 새로고침)

        } catch (SQLException e) {//DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(parent, "내 정보 변경 실패: " + e.getMessage());//실패 안내
            return false;//끝냄
        }
    }

    private static String toText(JPasswordField field) {//비밀번호 칸 → 문자열
        char[] chars = field.getPassword();//비밀번호를 char 배열로 꺼냄
        String text = new String(chars);//문자열로 변환
        Arrays.fill(chars, '\0');//보안을 위해 배열을 지움
        return text;//문자열 반환
    }
}
