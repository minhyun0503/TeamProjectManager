package teamproject.collab;//이 파일이 속한 패키지

import java.sql.Timestamp;//Timestamp: DB에서 읽은 날짜+시각 값
import java.time.LocalDateTime;//LocalDateTime: 날짜+시각 (년-월-일 시:분:초)
import java.time.format.DateTimeFormatter;//DateTimeFormatter: 날짜·시각을 원하는 모양의 글자로 바꾸는 클래스

public class TimeText {//날짜·시각을 글자로 만들어 주는 static 메서드 모음

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");//시:분:초 모양
    private static final DateTimeFormatter MONTH_DAY_TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss");//월-일 시:분:초 모양
    private static final DateTimeFormatter MONTH_DAY_MINUTE = DateTimeFormatter.ofPattern("MM-dd HH:mm");//월-일 시:분 모양
    private static final DateTimeFormatter DATE_MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");//연-월-일 시:분 모양

    public static String nowTime() {//지금 시각을 "21:38:05" 글자로 돌려주는 메서드
        return LocalDateTime.now().format(TIME);//지금 시각을 시:분:초 모양으로
    }

    public static String nowMonthDayTime() {//지금 시각을 "12-08 21:38:05" 글자로 돌려주는 메서드
        return LocalDateTime.now().format(MONTH_DAY_TIME);//지금 시각을 월-일 시:분:초 모양으로
    }

    public static String monthDayTime(Timestamp time) {//DB 시각을 "12-08 21:38:05" 글자로
        return time.toLocalDateTime().format(MONTH_DAY_TIME);//Timestamp → LocalDateTime으로 바꾼 뒤 모양 맞추기
    }

    public static String monthDayMinute(Timestamp time) {//DB 시각을 "12-08 21:38" 글자로
        return time.toLocalDateTime().format(MONTH_DAY_MINUTE);//Timestamp → LocalDateTime으로 바꾼 뒤 모양 맞추기
    }

    public static String dateMinute(Timestamp time) {//DB 시각을 "2026-12-08 21:38" 글자로
        return time.toLocalDateTime().format(DATE_MINUTE);//Timestamp → LocalDateTime으로 바꾼 뒤 모양 맞추기
    }
}
