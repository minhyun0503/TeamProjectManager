package teamproject.common; // 이 파일이 속한 패키지

// 로그인한 사용자 정보를 프로그램 전체에서 함께 쓰기 위한 클래스
// - 변수가 static이라서 객체를 만들지 않고 LoginUser.getName() 처럼 바로 쓸 수 있다.
// - 메모장 · 포스트잇 · 문서에서 "누가 썼는지" 기록할 때 사용한다.
public class LoginUser { // 로그인한 사람 정보를 모두가 같이 쓰는 클래스

    private static int userId = 0;      // users 표의 user_id (0이면 로그인 전)
    private static String name = "";    // users 표의 name
    private static int teamId = 0;      // 지금 보고 있는 팀 번호 (MainFrame에서 정함, 0이면 아직 없음)
    private static String teamName = ""; // 지금 보고 있는 팀 이름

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

    // 팀이 정해지면 MainFrame에서 호출 (내가 속한 팀 중 하나)
    public static void selectTeam(int id, String nameOfTeam) { // 팀 번호·이름 저장
        teamId = id; // 팀 번호 저장
        teamName = nameOfTeam; // 팀 이름 저장
    }

    public static int getTeamId() { // 팀 번호를 돌려줌
        return teamId; // 저장된 팀 번호 반환
    }

    public static String getTeamName() { // 팀 이름을 돌려줌
        return teamName; // 저장된 팀 이름 반환
    }
}
