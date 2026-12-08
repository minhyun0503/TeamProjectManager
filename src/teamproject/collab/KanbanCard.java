package teamproject.collab;//이 파일이 속한 패키지

public class KanbanCard {//칸반 카드 한 장(업무 하나)을 담는 클래스

    private int taskId;//업무 번호
    private String title;//업무명
    private String assigneeName;//담당자 이름
    private String dueDate;//마감일 글자 (예: 2026-12-08)
    private String status;//상태 ("할 일" / "진행 중" / "완료")

    public KanbanCard(int taskId, String title, String assigneeName, String dueDate, String status) {//생성자: 값 5개를 받아 저장
        this.taskId = taskId;//받은 업무 번호를 필드에 저장
        this.title = title;//받은 업무명을 필드에 저장
        this.assigneeName = assigneeName;//받은 담당자 이름을 필드에 저장
        this.dueDate = dueDate;//받은 마감일을 필드에 저장
        this.status = status;//받은 상태를 필드에 저장
    }

    public int getTaskId() {//업무 번호를 돌려주는 getter
        return taskId;//저장된 업무 번호 반환
    }

    public String getStatus() {//상태를 돌려주는 getter
        return status;//저장된 상태 반환
    }

    @Override//부모 클래스(Object)의 메서드를 다시 정의
    public String toString() {//JList가 목록에 보여 줄 글자
        return "[" + dueDate + "] " + title + " - " + assigneeName;//[마감일] 업무명 - 담당자
    }
}
