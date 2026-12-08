package teamproject.collab;//이 파일이 속한 패키지

import java.sql.Timestamp;//Timestamp: 날짜+시각 값

public class PageInfo {//문서 페이지 하나의 전체 내용을 담는 클래스

    private int pageId;//페이지 번호
    private String title;//제목
    private String content;//본문
    private String updatedByName;//마지막 수정자 이름
    private Timestamp updatedAt;//마지막 수정 시각

    public PageInfo(int pageId, String title, String content,//생성자: 값 5개를 받아 저장
            String updatedByName, Timestamp updatedAt) {//수정자와 수정 시각
        this.pageId = pageId;//받은 페이지 번호를 필드에 저장
        this.title = title;//받은 제목을 필드에 저장
        this.content = content;//받은 본문을 필드에 저장
        this.updatedByName = updatedByName;//받은 마지막 수정자 이름을 필드에 저장
        this.updatedAt = updatedAt;//받은 수정 시각을 필드에 저장
    }

    public int getPageId() {//페이지 번호를 돌려주는 getter
        return pageId;//저장된 페이지 번호 반환
    }

    public String getTitle() {//제목을 돌려주는 getter
        return title;//저장된 제목 반환
    }

    public String getContent() {//본문을 돌려주는 getter
        return content;//저장된 본문 반환
    }

    public String getUpdatedByName() {//마지막 수정자 이름을 돌려주는 getter
        return updatedByName;//저장된 이름 반환
    }

    public Timestamp getUpdatedAt() {//수정 시각을 돌려주는 getter
        return updatedAt;//저장된 시각 반환
    }
}
