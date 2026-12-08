package teamproject.collab;//이 파일이 속한 패키지

import java.sql.Timestamp;//Timestamp: 날짜+시각 값

public class MemoInfo {//팀 메모 하나를 담는 클래스

    private String content;//메모 내용
    private int version;//저장할 때마다 1씩 올라가는 번호
    private String updatedByName;//마지막으로 저장한 사람 이름 (없으면 null)
    private Timestamp updatedAt;//마지막 저장 시각 (없으면 null)

    public MemoInfo(String content, int version, String updatedByName, Timestamp updatedAt) {//생성자: 내용·번호·저장자·시각을 받아 저장
        this.content = content;//받은 내용을 필드에 저장
        this.version = version;//받은 메모 번호(version)를 필드에 저장
        this.updatedByName = updatedByName;//받은 마지막 수정자 이름을 필드에 저장
        this.updatedAt = updatedAt;//받은 수정 시각을 필드에 저장
    }

    public String getContent() {//내용을 돌려주는 getter
        return content;//저장된 내용 반환
    }

    public int getVersion() {//메모 번호(version)를 돌려주는 getter
        return version;//저장된 번호 반환
    }

    public String getUpdatedByName() {//마지막 수정자 이름을 돌려주는 getter
        return updatedByName;//저장된 이름 반환
    }

    public Timestamp getUpdatedAt() {//수정 시각을 돌려주는 getter
        return updatedAt;//저장된 시각 반환
    }
}
