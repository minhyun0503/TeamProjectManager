package teamproject.collab;//이 파일이 속한 패키지

import java.time.LocalDate;//LocalDate: 날짜(년-월-일)

public class TaskCard {//업무 하나를 담는 클래스 (칸반 카드와 달력 항목에 같이 씀)

    private int taskId;//업무 번호
    private String title;//업무명
    private String assigneeName;//담당자 이름
    private LocalDate dueDate;//마감일
    private String status;//상태 ("할 일" / "진행 중" / "완료")

    public TaskCard(int taskId, String title, String assigneeName, LocalDate dueDate, String status) {//생성자: 값 5개를 받아 저장
        this.taskId = taskId;//받은 업무 번호를 필드에 저장
        this.title = title;//받은 업무명을 필드에 저장
        this.assigneeName = assigneeName;//받은 담당자 이름을 필드에 저장
        this.dueDate = dueDate;//받은 마감일을 필드에 저장
        this.status = status;//받은 상태를 필드에 저장
    }

    public int getTaskId() {//업무 번호를 돌려주는 getter
        return taskId;//저장된 업무 번호 반환
    }

    public String getTitle() {//업무명을 돌려주는 getter
        return title;//저장된 업무명 반환
    }

    public String getAssigneeName() {//담당자 이름을 돌려주는 getter
        return assigneeName;//저장된 담당자 이름 반환
    }

    public LocalDate getDueDate() {//마감일을 돌려주는 getter
        return dueDate;//저장된 마감일 반환
    }

    public String getStatus() {//상태를 돌려주는 getter
        return status;//저장된 상태 반환
    }

    public boolean isOverdue() {//마감이 지난 미완료 업무인지 확인하는 메서드
        return !"완료".equals(status) && dueDate.isBefore(LocalDate.now());//미완료 + 마감일이 오늘보다 앞
    }

    @Override//부모 클래스(Object)의 메서드를 다시 정의
    public String toString() {//칸반 JList가 목록에 보여 줄 글자
        return "[" + dueDate + "] " + title + " - " + assigneeName;//[마감일] 업무명 - 담당자
    }
}
