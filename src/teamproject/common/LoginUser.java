package teamproject.common; // 이 파일이 속한 패키지

// 로그인한 사용자 정보를 프로그램 전체에서 함께 쓰기 위한 클래스
// - 변수가 static이라서 객체를 만들지 않고 LoginUser.getName() 처럼 바로 쓸 수 있다.
// - 메모장 · 포스트잇 · 문서에서 "누가 썼는지" 기록할 때 사용한다.
public class LoginUser { // 로그인한 사람 정보를 모두가 같이 쓰는 클래스

    // 현재는 1번 팀으로 고정 (팀 선택 기능은 추후 추가)
    // static final: 객체 없이 쓰는 상수 (값을 바꿀 수 없음)
    public static final int TEAM_ID = 1; // 팀 번호 상수 (지금은 1번 팀 고정)

    private static int userId = 0;      // users 표의 user_id (0이면 로그인 전)
    private static String name = "";    // users 표의 name

    // 로그인 성공 시 LoginFrame에서 호출
    public static void login(int id, String userName) { // 로그인 성공 시 번호·이름 저장
        userId = id; // 사용자 번호 저장
        name = userName; // 이름 저장
    }

    public static int getUserId() { // 사용자 번호를 돌려줌
        return userId; // 저장된 번호 반환
    }

    public static String getName() { // 이름을 돌려줌
        return name; // 저장된 이름 반환
    }
}
