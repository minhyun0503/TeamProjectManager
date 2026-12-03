package teamproject.progress; // 이 파일이 속한 패키지

import java.time.LocalDate; // LocalDate: 날짜(년-월-일)
import java.time.temporal.ChronoUnit; // ChronoUnit: 날짜 차이 계산 단위
import java.util.ArrayList; // ArrayList: 크기가 늘어나는 목록

// [이*주 담당 1] 업무 데이터를 보관하고 진행률과 남은 날짜를 계산합니다.
// LocalDate(java.time): 날짜(년-월-일)를 다루는 자바 클래스. ChronoUnit.DAYS.between(a, b)는 a부터 b까지 며칠인지 셉니다.
public class InlineProgressData { // 진행률 계산 클래스

    // 한 명의 팀원 정보를 담는 작은 클래스입니다.
    public static class Person { // 팀원 한 명을 담는 클래스
        private int userId; // 사용자 번호
        private String name; // 이름

        public Person(int userId, String name) { // 생성자: 번호와 이름 저장
            this.userId = userId; // 받은 사용자 번호를 필드에 저장
            this.name = name; // 받은 이름를 필드에 저장
        }
        public int getUserId() { return userId; } // 사용자 번호 값을 돌려주는 getter
        public String getName() { return name; } // 이름 값을 돌려주는 getter

        // 이름 선택 상자에 표시할 글자입니다.
        @Override
        public String toString() { return name + " (" + userId + ")"; } // 선택 상자에 '이름 (번호)'로 보이게
    }

    // 진행률 계산에 필요한 업무 정보 세 가지만 저장합니다.
    public static class Task { // 업무 한 개를 담는 클래스
        private int assigneeId; // 담당자 번호
        private String status; // 상태
        private LocalDate dueDate; // 마감일

        public Task(int assigneeId, String status, LocalDate dueDate) { // 생성자: 값 3개를 받아 저장
            this.assigneeId = assigneeId; // 받은 담당자 번호를 필드에 저장
            this.status = status; // 받은 상태를 필드에 저장
            this.dueDate = dueDate; // 받은 마감일를 필드에 저장
        }
        public int getAssigneeId() { return assigneeId; } // 담당자 번호 값을 돌려주는 getter
        public String getStatus() { return status; } // 상태 값을 돌려주는 getter
        public LocalDate getDueDate() { return dueDate; } // 마감일 값을 돌려주는 getter
    }

    // ArrayList는 여러 데이터를 순서대로 담는 목록입니다.
    private ArrayList<Person> people = new ArrayList<Person>(); // 팀원 목록
    private ArrayList<Task> tasks = new ArrayList<Task>(); // 업무 목록

    public ArrayList<Person> getPeople() { return people; } // people 값을 돌려주는 getter
    public ArrayList<Task> getTasks() { return tasks; } // tasks 값을 돌려주는 getter

    // userId가 0이면 팀 전체, 다른 숫자이면 해당 담당자의 업무만 셉니다.
    // users.user_id는 1부터 시작하므로 0을 '전체' 표시로 사용했습니다.
    public int getTotalCount(int userId) { // 업무 개수를 세는 메서드 (0이면 팀 전체)
        int total = 0; // 개수 0부터
        for (int i = 0; i < tasks.size(); i++) { // 업무를 하나씩
            Task task = tasks.get(i); // 업무 꺼내기
            if (userId == 0 || task.getAssigneeId() == userId) { // 전체이거나 그 담당자 업무면
                total++; // 1 더하기
            }
        }
        return total; // 개수 반환
    }

    public int getCompletedCount(int userId) { // 완료 개수를 세는 메서드
        int completed = 0; // 개수 0부터
        for (int i = 0; i < tasks.size(); i++) { // 업무를 하나씩
            Task task = tasks.get(i); // 업무 꺼내기
            if (userId == 0 || task.getAssigneeId() == userId) { // 전체이거나 그 담당자 업무면
                if ("완료".equals(task.getStatus())) { // 상태가 완료면
                    completed++; // 1 더하기
                }
            }
        }
        return completed; // 개수 반환
    }

    // 흐름 [업무 13] 진행률 % 계산 (setBar()에서 호출)
    public int getPercent(int userId) { // 진행률 % 계산 메서드
        int total = getTotalCount(userId); // 전체 개수
        int completed = getCompletedCount(userId); // 완료 개수
        if (total == 0) { // 업무가 없으면 (0으로 나누기 방지)
            return 0; // 업무가 없을 때 0으로 나누지 않도록 합니다.
        }
        // 100.0을 써서 소수점까지 계산한 뒤, 정수로 반올림합니다.
        double percent = completed * 100.0 / total; // 완료 × 100.0 ÷ 전체 (소수점까지)
        return (int) Math.round(percent); // 반올림해서 정수로
    }

    // 완료한 업무는 마감일이 지나도 지연으로 표시하지 않습니다.
    public static String getDeadline(String status, LocalDate dueDate, LocalDate today) { // 마감 안내 글자를 만드는 메서드
        if ("완료".equals(status)) { // 완료된 업무면
            return "완료"; // '완료'
        }
        if (dueDate == null) { // 마감일이 없으면
            return "마감일 없음"; // '마감일 없음'
        }
        // 오늘부터 마감일까지 며칠 차이인지 구합니다.
        long days = ChronoUnit.DAYS.between(today, dueDate); // 오늘부터 마감일까지 며칠
        if (days < 0) { // 지났으면
            return "지연 " + (-days) + "일"; // '지연 n일'
        }
        if (days == 0) { // 오늘이면
            return "오늘 마감"; // '오늘 마감'
        }
        return "D-" + days; // 남은 날짜
    }
}
