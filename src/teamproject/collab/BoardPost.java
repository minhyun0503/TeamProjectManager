package teamproject.collab;//이 파일이 속한 패키지

import java.sql.Timestamp;//Timestamp: 날짜+시각 값

public class BoardPost {//포스트잇 한 장을 담는 클래스

    private int postId;//글 번호
    private int userId;//작성자 번호 (본인 글인지 확인용)
    private String writerName;//작성자 이름
    private String content;//내용
    private String color;//색
    private int likes;//좋아요 수
    private Timestamp createdAt;//작성 시각

    public BoardPost(int postId, int userId, String writerName, String content,//생성자: 값 7개를 받아 저장
            String color, int likes, Timestamp createdAt) {//색·좋아요 수·작성 시각
        this.postId = postId;//받은 글 번호를 필드에 저장
        this.userId = userId;//받은 사용자 번호를 필드에 저장
        this.writerName = writerName;//받은 작성자 이름을 필드에 저장
        this.content = content;//받은 내용을 필드에 저장
        this.color = color;//받은 색을 필드에 저장
        this.likes = likes;//받은 좋아요 수를 필드에 저장
        this.createdAt = createdAt;//받은 작성 시각을 필드에 저장
    }

    public int getPostId() {//글 번호를 돌려주는 getter
        return postId;//저장된 글 번호 반환
    }

    public int getUserId() {//작성자 번호를 돌려주는 getter
        return userId;//저장된 작성자 번호 반환
    }

    public String getWriterName() {//작성자 이름을 돌려주는 getter
        return writerName;//저장된 작성자 이름 반환
    }

    public String getContent() {//내용을 돌려주는 getter
        return content;//저장된 내용 반환
    }

    public String getColor() {//색을 돌려주는 getter
        return color;//저장된 색 반환
    }

    public int getLikes() {//좋아요 수를 돌려주는 getter
        return likes;//저장된 좋아요 수 반환
    }

    public Timestamp getCreatedAt() {//작성 시각을 돌려주는 getter
        return createdAt;//저장된 작성 시각 반환
    }
}
