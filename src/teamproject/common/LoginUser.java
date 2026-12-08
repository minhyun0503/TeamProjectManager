package teamproject.common;

public class LoginUser {

    private static int userId = 0;
    private static String name = "";
    private static int teamId = 0;
    private static String teamName = "";

    public static void login(int id, String userName) {
        userId = id;
        name = userName;
    }

    public static int getUserId() {
        return userId;
    }

    public static String getName() {
        return name;
    }

    public static void selectTeam(int id, String nameOfTeam) {
        teamId = id;
        teamName = nameOfTeam;
    }

    public static int getTeamId() {
        return teamId;
    }

    public static String getTeamName() {
        return teamName;
    }
}
