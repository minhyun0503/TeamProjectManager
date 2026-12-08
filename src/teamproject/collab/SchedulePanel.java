package teamproject.collab;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class SchedulePanel extends JPanel {

    private static final int MAX_LINES = 3;

    private static final String COLOR_TASK = "#1565C0";
    private static final String COLOR_DONE = "#9E9E9E";
    private static final String COLOR_OVERDUE = "#D32F2F";

    private final Connection conn;
    private final int teamId;

    private YearMonth currentMonth;
    private JLabel monthLabel;
    private JPanel dayGrid;

    public SchedulePanel(Connection conn, int teamId) {
        this.conn = conn;
        this.teamId = teamId;
        this.currentMonth = YearMonth.now();

        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton prevButton = new JButton("◀ 이전 달");
        JButton nextButton = new JButton("다음 달 ▶");
        JButton todayButton = new JButton("오늘");
        JButton refreshButton = new JButton("새로고침");
        monthLabel = new JLabel();
        monthLabel.setFont(new Font("맑은 고딕", Font.BOLD, 16));
        topPanel.add(prevButton);
        topPanel.add(monthLabel);
        topPanel.add(nextButton);
        topPanel.add(todayButton);
        topPanel.add(refreshButton);
        add(topPanel, BorderLayout.NORTH);

        JPanel calendarBody = new JPanel(new BorderLayout());
        JPanel weekHeader = new JPanel(new GridLayout(1, 7));
        String[] weekNames = {"일", "월", "화", "수", "목", "금", "토"};
        for (int i = 0; i < weekNames.length; i++) {
            JLabel label = new JLabel(weekNames[i], SwingConstants.CENTER);
            label.setFont(new Font("맑은 고딕", Font.BOLD, 13));
            if (i == 0) {
                label.setForeground(Color.RED);
            } else if (i == 6) {
                label.setForeground(Color.BLUE);
            }
            weekHeader.add(label);
        }
        calendarBody.add(weekHeader, BorderLayout.NORTH);

        dayGrid = new JPanel(new GridLayout(6, 7, 2, 2));
        calendarBody.add(dayGrid, BorderLayout.CENTER);
        add(calendarBody, BorderLayout.CENTER);

        JLabel legend = new JLabel("<html>"
                + "<font color='" + COLOR_TASK + "'>■ 업무 마감</font>&nbsp;&nbsp;"
                + "<font color='" + COLOR_OVERDUE + "'>■ 마감 지남(미완료)</font>&nbsp;&nbsp;"
                + "<font color='" + COLOR_DONE + "'>■ 완료한 업무</font>"
                + "&nbsp;&nbsp;·&nbsp;&nbsp;날짜를 누르면 자세히 보여줍니다</html>");
        add(legend, BorderLayout.SOUTH);

        prevButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // 흐름 [달력 1] 달 이동 → currentMonth 바꾸고 → reload()
                currentMonth = currentMonth.minusMonths(1);
                reload();
            }
        });
        nextButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                currentMonth = currentMonth.plusMonths(1);
                reload();
            }
        });
        todayButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                currentMonth = YearMonth.now();
                reload();
            }
        });
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                reload();
            }
        });

        reload();
    }

    public void reload() {
        LocalDate first = currentMonth.atDay(1);
        LocalDate last = currentMonth.atEndOfMonth();

        List<ScheduleDAO.CalendarItem> items;
        try {
            // 흐름 [달력 2] 한 달치 업무 마감 읽기 → ScheduleDAO.loadMonthItems()
            items = ScheduleDAO.loadMonthItems(conn, teamId, first, last);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "달력 불러오기 실패: " + e.getMessage());
            return;
        }

        monthLabel.setText(currentMonth.getYear() + "년 " + currentMonth.getMonthValue() + "월");

        // 흐름 [달력 4] 격자를 비우고 날짜 칸을 처음부터 다시 만든다
        dayGrid.removeAll();

        int blank = first.getDayOfWeek().getValue() % 7;
        for (int i = 0; i < blank; i++) {
            dayGrid.add(new JLabel(""));
        }

        for (int day = 1; day <= currentMonth.lengthOfMonth(); day++) {
            LocalDate date = currentMonth.atDay(day);
            List<ScheduleDAO.CalendarItem> dayItems = itemsOf(items, date);
            dayGrid.add(makeDayButton(date, dayItems));
        }

        int used = blank + currentMonth.lengthOfMonth();
        for (int i = used; i < 42; i++) {
            dayGrid.add(new JLabel(""));
        }

        dayGrid.revalidate();
        dayGrid.repaint();
    }

    private List<ScheduleDAO.CalendarItem> itemsOf(List<ScheduleDAO.CalendarItem> items, LocalDate date) {
        List<ScheduleDAO.CalendarItem> result = new ArrayList<>();
        for (ScheduleDAO.CalendarItem item : items) {
            if (item.getDate().isEqual(date)) {
                result.add(item);
            }
        }
        return result;
    }

    private JButton makeDayButton(LocalDate date, List<ScheduleDAO.CalendarItem> dayItems) {
        String dayColor = "#000000";
        if (date.getDayOfWeek().getValue() == 7) {
            dayColor = "#D32F2F";
        } else if (date.getDayOfWeek().getValue() == 6) {
            dayColor = "#1565C0";
        }

        StringBuilder html = new StringBuilder("<html>");
        html.append("<b><font color='").append(dayColor).append("'>")
                .append(date.getDayOfMonth()).append("</font></b>");

        for (int i = 0; i < dayItems.size() && i < MAX_LINES; i++) {
            ScheduleDAO.CalendarItem item = dayItems.get(i);
            html.append("<br><font color='").append(colorOf(item)).append("'>")
                    .append("• ")
                    .append(escape(shorten(item.getTitle())))
                    .append("</font>");
        }
        if (dayItems.size() > MAX_LINES) {
            html.append("<br>외 ").append(dayItems.size() - MAX_LINES).append("개");
        }
        html.append("</html>");

        JButton button = new JButton(html.toString());
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setVerticalAlignment(SwingConstants.TOP);
        button.setMargin(new Insets(2, 4, 2, 4));
        button.setFont(new Font("맑은 고딕", Font.PLAIN, 11));
        button.setFocusPainted(false);
        button.setBackground(Color.WHITE);

        if (date.isEqual(LocalDate.now())) {
            button.setBackground(new Color(255, 249, 196));
            button.setBorder(BorderFactory.createLineBorder(new Color(255, 160, 0), 2));
        }

        button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // 흐름 [달력 5] 날짜 칸 클릭 → showDayDetail()
                showDayDetail(date, dayItems);
            }
        });
        return button;
    }

    private void showDayDetail(LocalDate date, List<ScheduleDAO.CalendarItem> dayItems) {
        if (dayItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, date + "\n이날 마감인 업무가 없습니다.");
            return;
        }

        StringBuilder text = new StringBuilder();
        text.append(date).append("\n\n");
        for (ScheduleDAO.CalendarItem item : dayItems) {
            text.append("• ").append(item.getTitle())
                    .append("  ·  담당: ").append(item.getAssigneeName())
                    .append("  ·  상태: ").append(item.getStatus());
            if (item.isOverdue()) {
                text.append("  (마감 지남)");
            }
            text.append("\n");
        }
        JOptionPane.showMessageDialog(this, text.toString(), "이날 마감 업무",
                JOptionPane.PLAIN_MESSAGE);
    }

    private String colorOf(ScheduleDAO.CalendarItem item) {
        if ("완료".equals(item.getStatus())) {
            return COLOR_DONE;
        }
        if (item.isOverdue()) {
            return COLOR_OVERDUE;
        }
        return COLOR_TASK;
    }

    private String shorten(String title) {
        if (title.length() > 8) {
            return title.substring(0, 8) + "…";
        }
        return title;
    }

    private String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
