package teamproject.collab;//이 파일이 속한 패키지

import java.sql.Timestamp;//Timestamp: 날짜+시각 값 (글자로 바꾸면 "2026-12-08 21:38:05.0" 모양)

public class TimeText {//날짜·시각을 글자로 만들어 주는 static 메서드 모음

    public static String now() {//지금 시각 전체 글자를 돌려주는 메서드
        Timestamp time = new Timestamp(System.currentTimeMillis());//지금 시각(밀리초)으로 Timestamp 객체 생성
        return time.toString();//예) "2026-12-08 21:38:05.123"
    }

    public static String today() {//오늘 날짜 글자를 돌려주는 메서드
        return now().substring(0, 10);//0~9번째 글자: "2026-12-08"
    }

    public static String nowTime() {//지금 시:분:초 글자를 돌려주는 메서드
        return now().substring(11, 19);//11~18번째 글자: "21:38:05"
    }

    public static String monthDayTime(Timestamp time) {//월-일 시:분:초 글자
        return time.toString().substring(5, 19);//5~18번째 글자: "12-08 21:38:05"
    }

    public static String monthDayMinute(Timestamp time) {//월-일 시:분 글자
        return time.toString().substring(5, 16);//5~15번째 글자: "12-08 21:38"
    }

    public static String dateMinute(Timestamp time) {//연-월-일 시:분 글자
        return time.toString().substring(0, 16);//0~15번째 글자: "2026-12-08 21:38"
    }

    public static String makeDate(int year, int month, int day) {//연·월·일 숫자를 "2026-12-08" 모양 글자로 만드는 메서드
        return year + "-" + twoDigits(month) + "-" + twoDigits(day);//가운데에 - 를 넣어 이어 붙임
    }

    private static String twoDigits(int number) {//한 자리 숫자 앞에 0을 붙이는 메서드
        if (number < 10) {//10보다 작으면 (한 자리)
            return "0" + number;//예) 8 → "08"
        }
        return "" + number;//두 자리는 그대로 글자로
    }
}
