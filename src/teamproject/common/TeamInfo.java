package teamproject.common;//이 파일이 속한 패키지

public class TeamInfo {//팀 하나(번호·이름)를 담는 클래스

    private int teamId;//팀 번호
    private String teamName;//팀 이름

    public TeamInfo(int teamId, String teamName) {//생성자: 값 2개를 받아 저장
        this.teamId = teamId;//받은 팀 번호를 필드에 저장
        this.teamName = teamName;//받은 팀 이름을 필드에 저장
    }

    public int getTeamId() {//팀 번호를 돌려주는 getter
        return teamId;//저장된 팀 번호 반환
    }

    public String getTeamName() {//팀 이름을 돌려주는 getter
        return teamName;//저장된 팀 이름 반환
    }

    @Override//부모 클래스(Object)의 메서드를 다시 정의
    public String toString() {//선택창이 목록에 보여 줄 글자
        return teamName + " (" + teamId + "번 팀)";//예) 자바프로그래밍 3조 (1번 팀)
    }
}
