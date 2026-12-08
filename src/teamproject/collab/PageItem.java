package teamproject.collab;//이 파일이 속한 패키지

public class PageItem {//문서 목록에 보여 줄 페이지 (번호+제목)

    private int pageId;//페이지 번호
    private String title;//제목

    public PageItem(int pageId, String title) {//생성자: 번호와 제목 저장
        this.pageId = pageId;//받은 페이지 번호를 필드에 저장
        this.title = title;//받은 제목을 필드에 저장
    }

    public int getPageId() {//페이지 번호를 돌려주는 getter
        return pageId;//저장된 페이지 번호 반환
    }

    @Override//부모 클래스(Object)의 메서드를 다시 정의
    public String toString() {//JList가 목록에 보여 줄 글자
        return title;//제목을 보여 줌
    }
}
