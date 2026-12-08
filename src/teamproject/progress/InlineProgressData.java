package teamproject.progress;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

public class InlineProgressData {

    public static class Person {
        private int userId;
        private String name;

        public Person(int userId, String name) {
            this.userId = userId;
            this.name = name;
        }
        public int getUserId() { return userId; }
        public String getName() { return name; }

        @Override
        public String toString() { return name + " (" + userId + ")"; }
    }

    public static class Task {
        private int assigneeId;
        private String status;
        private LocalDate dueDate;

        public Task(int assigneeId, String status, LocalDate dueDate) {
            this.assigneeId = assigneeId;
            this.status = status;
            this.dueDate = dueDate;
        }
        public int getAssigneeId() { return assigneeId; }
        public String getStatus() { return status; }
        public LocalDate getDueDate() { return dueDate; }
    }

    private ArrayList<Person> people = new ArrayList<Person>();
    private ArrayList<Task> tasks = new ArrayList<Task>();

    public ArrayList<Person> getPeople() { return people; }
    public ArrayList<Task> getTasks() { return tasks; }

    public int getTotalCount(int userId) {
        int total = 0;
        for (int i = 0; i < tasks.size(); i++) {
            Task task = tasks.get(i);
            if (userId == 0 || task.getAssigneeId() == userId) {
                total++;
            }
        }
        return total;
    }

    public int getCompletedCount(int userId) {
        int completed = 0;
        for (int i = 0; i < tasks.size(); i++) {
            Task task = tasks.get(i);
            if (userId == 0 || task.getAssigneeId() == userId) {
                if ("완료".equals(task.getStatus())) {
                    completed++;
                }
            }
        }
        return completed;
    }

    // 흐름 [업무 13] 진행률 % 계산 (setBar()에서 호출)
    public int getPercent(int userId) {
        int total = getTotalCount(userId);
        int completed = getCompletedCount(userId);
        if (total == 0) {
            return 0;
        }
        double percent = completed * 100.0 / total;
        return (int) Math.round(percent);
    }

    public static String getDeadline(String status, LocalDate dueDate, LocalDate today) {
        if ("완료".equals(status)) {
            return "완료";
        }
        if (dueDate == null) {
            return "마감일 없음";
        }
        long days = ChronoUnit.DAYS.between(today, dueDate);
        if (days < 0) {
            return "지연 " + (-days) + "일";
        }
        if (days == 0) {
            return "오늘 마감";
        }
        return "D-" + days;
    }
}
