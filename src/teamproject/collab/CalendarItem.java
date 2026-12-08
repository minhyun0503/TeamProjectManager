package teamproject.collab;//이 파일이 속한 패키지

import java.time.LocalDate;//LocalDate: 날짜(년-월-일)

public class CalendarItem {//달력에 표시할 업무 마감 하나를 담는 클래스

    private LocalDate date;//마감일
    private String title;//업무명
    private String status;//업무 상태 ("할 일" / "진행 중" / "완료")
    private String assigneeName;//담당자 이름

    public CalendarItem(LocalDate date, String title, String status, String assigneeName) {//생성자: 값 4개를 받아 저장
        this.date = date;//받은 마감일을 필드에 저장
        this.title = title;//받은 업무명을 필드에 저장
        this.status = status;//받은 상태를 필드에 저장
        this.assigneeName = assigneeName;//받은 담당자 이름을 필드에 저장
    }

    public LocalDate getDate() {//마감일을 돌려주는 getter
        return date;//저장된 마감일 반환
    }

    public String getTitle() {//업무명을 돌려주는 getter
        return title;//저장된 업무명 반환
    }

    public String getStatus() {//상태를 돌려주는 getter
        return status;//저장된 상태 반환
    }

    public String getAssigneeName() {//담당자 이름을 돌려주는 getter
        return assigneeName;//저장된 담당자 이름 반환
    }

    public boolean isOverdue() {//마감이 지난 미완료 업무인지 확인하는 메서드
        boolean done = "완료".equals(status);//완료한 업무인지
        boolean past = date.isBefore(LocalDate.now());//마감일이 오늘보다 앞이면 지난 날짜
        return !done && past;//미완료 + 마감일 지남
    }
}
