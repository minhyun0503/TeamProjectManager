package teamproject.collab;//이 파일이 속한 패키지

import java.awt.BorderLayout;//BorderLayout: 위·아래·좌·우·가운데 배치
import java.awt.Color;//Color: 색
import java.awt.FlowLayout;//FlowLayout: 한 줄로 차례대로 배치
import java.awt.Font;//Font: 글꼴
import java.awt.GridLayout;//GridLayout: 격자(행·열) 배치
import java.awt.Insets;//Insets: 버튼 안쪽 여백
import java.awt.event.ActionEvent;//ActionEvent: 버튼 클릭 이벤트
import java.awt.event.ActionListener;//ActionListener: 버튼 클릭을 감지하는 인터페이스
import java.sql.Connection;//Connection: DB 연결 객체
import java.sql.SQLException;//SQLException: DB 관련 오류
import java.util.ArrayList;//ArrayList: 크기가 늘어나는 목록
import java.util.List;//List: 목록 인터페이스

import javax.swing.BorderFactory;//BorderFactory: 테두리·여백 만들기
import javax.swing.JButton;//JButton: 버튼
import javax.swing.JLabel;//JLabel: 글자 표시
import javax.swing.JOptionPane;//JOptionPane: 팝업 창
import javax.swing.JPanel;//JPanel: 부품을 담는 판
import javax.swing.SwingConstants;//SwingConstants: 글자 정렬 상수

public class SchedulePanel extends JPanel implements ActionListener {//JPanel을 상속하고 버튼 클릭 인터페이스를 구현한 일정(달력) 화면

    private static final int MAX_LINES = 3;//한 칸에 보여줄 최대 항목 수 (넘으면 "외 N개")
    private static final int[] DAYS_OF_MONTH = {31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};//1~12월의 날 수 (2월은 평년 기준)

    private static final String COLOR_TASK = "#1565C0";//업무 마감 (할 일·진행 중): 파랑
    private static final String COLOR_DONE = "#9E9E9E";//완료한 업무: 회색
    private static final String COLOR_OVERDUE = "#D32F2F";//마감 지난 미완료 업무: 빨강

    private Connection conn;//DB 연결
    private int teamId;//팀 번호

    private int year;//지금 보고 있는 연도
    private int month;//지금 보고 있는 달 (1~12)
    private List<CalendarItem> monthItems = new ArrayList<>();//지금 보고 있는 달의 업무 마감 목록

    private JLabel monthLabel;//"2026년 12월" 글자
    private JPanel dayGrid;//날짜 칸들이 들어가는 격자 판
    private JButton prevButton;//이전 달 버튼 (actionPerformed에서 비교하려고 필드로 둠)
    private JButton nextButton;//다음 달 버튼
    private JButton todayButton;//오늘 버튼
    private JButton refreshButton;//새로고침 버튼

    public SchedulePanel(Connection conn, int teamId) {//일정(달력) 화면 생성자
        this.conn = conn;//받은 DB 연결을 필드에 저장
        this.teamId = teamId;//받은 팀 번호를 필드에 저장
        goToThisMonth();//처음에는 이번 달

        setLayout(new BorderLayout(5, 5));//바깥 배치 (간격 5)
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));//가장자리 여백 10

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));//가운데 정렬 패널
        prevButton = new JButton("◀ 이전 달");//이전 달 버튼
        nextButton = new JButton("다음 달 ▶");//다음 달 버튼
        todayButton = new JButton("오늘");//이번 달로 돌아가는 버튼
        refreshButton = new JButton("새로고침");//다시 읽기 버튼
        monthLabel = new JLabel();//년·월 글자 (reload에서 채움)
        monthLabel.setFont(new Font("맑은 고딕", Font.BOLD, 16));//글꼴: 맑은 고딕, 굵게, 16
        topPanel.add(prevButton);//이전 달 버튼 추가
        topPanel.add(monthLabel);//년·월 글자 추가
        topPanel.add(nextButton);//다음 달 버튼 추가
        topPanel.add(todayButton);//오늘 버튼 추가
        topPanel.add(refreshButton);//새로고침 버튼 추가
        add(topPanel, BorderLayout.NORTH);//위쪽에 붙임

        JPanel calendarBody = new JPanel(new BorderLayout());//요일 줄과 날짜 격자를 담는 판
        JPanel weekHeader = new JPanel(new GridLayout(1, 7));//요일 7칸
        String[] weekNames = {"일", "월", "화", "수", "목", "금", "토"};//일요일부터 시작
        for (int i = 0; i < weekNames.length; i++) {//요일 7개 반복
            JLabel label = new JLabel(weekNames[i], SwingConstants.CENTER);//가운데 정렬 글자
            label.setFont(new Font("맑은 고딕", Font.BOLD, 13));//굵은 글꼴
            if (i == 0) {//일요일
                label.setForeground(Color.RED);//빨간 글자
            } else if (i == 6) {//토요일
                label.setForeground(Color.BLUE);//파란 글자
            }
            weekHeader.add(label);//요일 줄에 추가
        }
        calendarBody.add(weekHeader, BorderLayout.NORTH);//요일 줄을 위에

        dayGrid = new JPanel(new GridLayout(6, 7, 2, 2));//6주 × 7일 격자 (간격 2)
        calendarBody.add(dayGrid, BorderLayout.CENTER);//날짜 격자를 가운데에
        add(calendarBody, BorderLayout.CENTER);//가운데에 붙임

        JLabel legend = new JLabel("<html>"//아래쪽 색 설명 글자 (HTML로 색 지정)
                + "<font color='" + COLOR_TASK + "'>■ 업무 마감</font>&nbsp;&nbsp;"//파란색: 업무 마감
                + "<font color='" + COLOR_OVERDUE + "'>■ 마감 지남(미완료)</font>&nbsp;&nbsp;"//빨간색: 마감 지남
                + "<font color='" + COLOR_DONE + "'>■ 완료한 업무</font>"//회색: 완료한 업무
                + "&nbsp;&nbsp;·&nbsp;&nbsp;날짜를 누르면 자세히 보여줍니다</html>");//색 설명 글자
        add(legend, BorderLayout.SOUTH);//아래쪽에 붙임

        prevButton.addActionListener(this);//버튼을 누르면 이 객체의 actionPerformed()가 호출되도록 등록
        nextButton.addActionListener(this);//버튼을 누르면 이 객체의 actionPerformed()가 호출되도록 등록
        todayButton.addActionListener(this);//버튼을 누르면 이 객체의 actionPerformed()가 호출되도록 등록
        refreshButton.addActionListener(this);//버튼을 누르면 이 객체의 actionPerformed()가 호출되도록 등록

        reload();//처음 달력 그리기
    }

    @Override//ActionListener 인터페이스의 메서드를 구현
    public void actionPerformed(ActionEvent e) {//버튼을 누르면 자동 호출
        Object source = e.getSource();//누른 버튼 객체
        if (source == prevButton) {//이전 달 버튼이면
            month--;//한 달 전으로
            if (month < 1) {//1월보다 앞이면
                month = 12;//12월로
                year--;//작년
            }
            reload();//달력 다시 그리기
        } else if (source == nextButton) {//다음 달 버튼이면
            month++;//한 달 뒤로
            if (month > 12) {//12월을 넘으면
                month = 1;//1월로
                year++;//내년
            }
            reload();//달력 다시 그리기
        } else if (source == todayButton) {//오늘 버튼이면
            goToThisMonth();//이번 달로
            reload();//달력 다시 그리기
        } else if (source == refreshButton) {//새로고침 버튼이면
            reload();//달력 다시 그리기 (업무가 바뀌었을 때)
        } else {//그 밖에는 날짜 칸 버튼 (actionCommand에 날짜 숫자를 넣어 둠)
            int day = Integer.parseInt(e.getActionCommand());//"8" → 8 (Wrapper 클래스로 글자를 정수로)
            showDayDetail(day);//그날 항목 팝업
        }
    }

    public void reload() {//달력 다시 그리는 메서드
        int lastDay = lengthOfMonth(year, month);//이번 달 마지막 날 (28~31)
        String first = TimeText.makeDate(year, month, 1);//이번 달 1일 글자
        String last = TimeText.makeDate(year, month, lastDay);//이번 달 마지막 날 글자

        try {//오류가 날 수 있는 코드 시작
            monthItems = ScheduleDAO.loadMonthItems(conn, teamId, first, last);//DB에서 이번 달 업무 마감 읽기
        } catch (SQLException e) {//DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "달력 불러오기 실패: " + e.getMessage());//실패 안내 팝업
            return;//달력을 그리지 않고 끝냄
        }

        monthLabel.setText(year + "년 " + month + "월");//년·월 글자

        dayGrid.removeAll();//기존 칸 모두 지우기

        int blank = dayOfWeek(year, month, 1);//1일의 요일 번호 (0=일 ~ 6=토) = 1일 앞 빈칸 수
        for (int i = 0; i < blank; i++) {//빈칸 수만큼
            dayGrid.add(new JLabel(""));//빈 칸 추가
        }

        for (int day = 1; day <= lastDay; day++) {//1일부터 마지막 날까지
            int week = (blank + day - 1) % 7;//이 칸의 요일 번호 (0=일 ~ 6=토)
            dayGrid.add(makeDayButton(day, week));//날짜 칸(버튼) 추가
        }

        int used = blank + lastDay;//지금까지 채운 칸 수
        for (int i = used; i < 42; i++) {//6주(42칸)를 다 채울 때까지
            dayGrid.add(new JLabel(""));//빈 칸 추가 (달마다 칸 크기가 같게)
        }

        dayGrid.revalidate();//배치 다시 계산
        dayGrid.repaint();//화면 다시 그리기
    }

    private void goToThisMonth() {//오늘 날짜로 year·month를 맞추는 메서드
        String today = TimeText.today();//오늘 날짜 글자 (예: "2026-12-08")
        year = Integer.parseInt(today.substring(0, 4));//앞 4글자 "2026" → 2026
        month = Integer.parseInt(today.substring(5, 7));//5~6번째 글자 "12" → 12
    }

    private boolean isLeapYear(int y) {//윤년인지 확인하는 메서드
        return (y % 4 == 0 && y % 100 != 0) || y % 400 == 0;//4로 나눠지고 100으로 안 나눠지거나, 400으로 나눠지면 윤년
    }

    private int lengthOfMonth(int y, int m) {//그 달의 날 수를 돌려주는 메서드
        if (m == 2 && isLeapYear(y)) {//윤년의 2월이면
            return 29;//29일
        }
        return DAYS_OF_MONTH[m - 1];//배열에서 꺼냄 (1월은 0번 칸)
    }

    private int dayOfWeek(int y, int m, int d) {//요일 번호를 계산하는 메서드 (0=일, 1=월, … 6=토)
        int total = 0;//1년 1월 1일부터 센 날 수
        for (int i = 1; i < y; i++) {//작년까지 한 해씩
            if (isLeapYear(i)) {//윤년이면
                total += 366;//366일
            } else {//평년이면
                total += 365;//365일
            }
        }
        for (int i = 1; i < m; i++) {//올해 지난달까지 한 달씩
            total += lengthOfMonth(y, i);//그 달의 날 수를 더함
        }
        total += d;//이번 달 날짜를 더함
        return total % 7;//1년 1월 1일이 월요일이라서 7로 나눈 나머지가 곧 요일 번호
    }

    private List<CalendarItem> itemsOf(int day) {//그날 마감인 항목만 골라내는 메서드
        String date = TimeText.makeDate(year, month, day);//그날 날짜 글자
        List<CalendarItem> result = new ArrayList<>();//결과 목록
        for (CalendarItem item : monthItems) {//이번 달 항목을 하나씩 확인
            if (item.getDate().equals(date)) {//날짜 글자가 같으면
                result.add(item);//결과에 추가
            }
        }
        return result;//골라낸 목록 반환
    }

    private JButton makeDayButton(int day, int week) {//날짜 칸 버튼을 만드는 메서드
        List<CalendarItem> dayItems = itemsOf(day);//이 날짜의 항목

        String dayColor = "#000000";//기본 검정
        if (week == 0) {//일요일
            dayColor = "#D32F2F";//빨강
        } else if (week == 6) {//토요일
            dayColor = "#1565C0";//파랑
        }

        StringBuffer html = new StringBuffer("<html>");//HTML 글자를 이어 붙일 StringBuffer
        html.append("<b><font color='").append(dayColor).append("'>");//굵은 날짜 숫자 시작
        html.append(day).append("</font></b>");//날짜 숫자

        for (int i = 0; i < dayItems.size() && i < MAX_LINES; i++) {//최대 3개까지
            CalendarItem item = dayItems.get(i);//i번째 항목
            html.append("<br><font color='").append(colorOf(item)).append("'>");//줄바꿈 + 색 지정
            html.append("• ");//앞에 점
            html.append(escape(shorten(item.getTitle())));//항목 제목 (짧게)
            html.append("</font>");//색 끝
        }
        if (dayItems.size() > MAX_LINES) {//3개를 넘으면
            html.append("<br>외 ").append(dayItems.size() - MAX_LINES).append("개");//나머지 개수 표시
        }
        html.append("</html>");//HTML 끝

        JButton button = new JButton(html.toString());//날짜 칸 버튼
        button.setHorizontalAlignment(SwingConstants.LEFT);//글자 왼쪽 정렬
        button.setVerticalAlignment(SwingConstants.TOP);//글자 위쪽 정렬
        button.setMargin(new Insets(2, 4, 2, 4));//안쪽 여백을 작게
        button.setFont(new Font("맑은 고딕", Font.PLAIN, 11));//작은 글꼴
        button.setFocusPainted(false);//클릭 후 테두리 점선 없애기
        button.setBackground(Color.WHITE);//기본 흰 배경

        if (TimeText.makeDate(year, month, day).equals(TimeText.today())) {//오늘 칸이면
            button.setBackground(new Color(255, 249, 196));//연한 노랑 배경
            button.setBorder(BorderFactory.createLineBorder(new Color(255, 160, 0), 2));//주황 테두리
        }

        button.setActionCommand("" + day);//누른 칸이 며칠인지 알 수 있게 날짜 숫자를 글자로 넣어 둠
        button.addActionListener(this);//버튼을 누르면 이 객체의 actionPerformed()가 호출되도록 등록
        return button;//완성된 날짜 칸 반환
    }

    private void showDayDetail(int day) {//하루 상세 팝업 메서드
        String date = TimeText.makeDate(year, month, day);//그날 날짜 글자
        List<CalendarItem> dayItems = itemsOf(day);//그날 항목

        if (dayItems.isEmpty()) {//항목이 없으면
            JOptionPane.showMessageDialog(this, date + "\n이날 마감인 업무가 없습니다.");//안내
            return;//끝냄
        }

        StringBuffer text = new StringBuffer();//팝업 글자를 이어 붙일 StringBuffer
        text.append(date).append("\n\n");//첫 줄: 날짜
        for (CalendarItem item : dayItems) {//항목을 하나씩
            text.append("• ").append(item.getTitle());//업무명
            text.append("  ·  담당: ").append(item.getAssigneeName());//담당자
            text.append("  ·  상태: ").append(item.getStatus());//상태
            if (item.isOverdue()) {//마감이 지났으면
                text.append("  (마감 지남)");//지연 표시
            }
            text.append("\n");//줄바꿈
        }
        JOptionPane.showMessageDialog(this, text.toString(), "이날 마감 업무",//팝업 띄우기
                JOptionPane.PLAIN_MESSAGE);//아이콘 없음
    }

    private String colorOf(CalendarItem item) {//항목 색 고르기
        if ("완료".equals(item.getStatus())) {//완료한 업무
            return COLOR_DONE;//회색
        }
        if (item.isOverdue()) {//마감 지난 미완료 업무
            return COLOR_OVERDUE;//빨강
        }
        return COLOR_TASK;//할 일·진행 중은 파랑
    }

    private String shorten(String title) {//제목 줄이기
        if (title.length() > 8) {//8자를 넘으면
            return title.substring(0, 8) + "…";//앞 8자 + …
        }
        return title;//짧으면 그대로
    }

    private String escape(String text) {//HTML 특수문자 바꾸기
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");//& 먼저 바꿔야 함
    }
}
