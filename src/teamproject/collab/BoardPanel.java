package teamproject.collab;//이 파일이 속한 패키지

import java.awt.BorderLayout;//BorderLayout: 위·아래·좌·우·가운데 배치
import java.awt.Color;//Color: 색
import java.awt.Dimension;//Dimension: 가로·세로 크기
import java.awt.FlowLayout;//FlowLayout: 한 줄로 차례대로 배치
import java.awt.Font;//Font: 글꼴
import java.awt.GridLayout;//GridLayout: 격자(행·열) 배치
import java.awt.event.ActionEvent;//ActionEvent: 버튼 클릭 이벤트
import java.awt.event.ActionListener;//ActionListener: 버튼 클릭을 감지하는 인터페이스
import java.sql.Connection;//Connection: DB 연결 객체
import java.sql.SQLException;//SQLException: DB 관련 오류
import java.util.List;//List: 목록 인터페이스

import javax.swing.BorderFactory;//BorderFactory: 테두리·여백 만들기
import javax.swing.JButton;//JButton: 버튼
import javax.swing.JComboBox;//JComboBox: 선택 상자
import javax.swing.JLabel;//JLabel: 글자 표시
import javax.swing.JOptionPane;//JOptionPane: 팝업 창
import javax.swing.JPanel;//JPanel: 부품을 담는 판
import javax.swing.JScrollPane;//JScrollPane: 스크롤 영역
import javax.swing.JTextArea;//JTextArea: 여러 줄 입력칸
import javax.swing.Timer;//Timer: 정해진 간격마다 실행하는 스윙 타이머
import teamproject.common.LoginUser;//DB·공통 담당 LoginUser 클래스를 쓰려고 가져옴

public class BoardPanel extends JPanel implements ActionListener {//JPanel을 상속하고 버튼 클릭 인터페이스를 구현한 아이디어 보드 화면

    private static final int REFRESH_MILLIS = 5000;//자동 새로고침 간격: 5초

    private Connection conn;//DB 연결
    private int teamId;//팀 번호

    private JPanel cardArea;//카드가 붙는 영역
    private JLabel infoLabel;//카드 수 · 새로고침 시각 안내
    private String lastSnapshot = "";//마지막으로 그린 목록 요약 (바뀌었는지 비교용)
    private JButton addButton;//포스트잇 붙이기 버튼 (actionPerformed에서 비교하려고 필드로 둠)
    private JButton refreshButton;//새로고침 버튼
    private Timer refreshTimer;//5초 자동 새로고침 타이머

    public BoardPanel(Connection conn, int teamId) {//보드 생성자
        this.conn = conn;//받은 DB 연결를 필드에 저장
        this.teamId = teamId;//받은 팀 번호를 필드에 저장

        setLayout(new BorderLayout(5, 5));//바깥 배치 (간격 5)
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));//가장자리 여백 10

        JPanel topPanel = new JPanel(new BorderLayout());//위쪽 패널
        JLabel titleLabel = new JLabel("아이디어 보드  ·  자유롭게 포스트잇을 붙여 의견을 나눠요");//제목 글자
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 15));//글꼴: 맑은 고딕, 굵게, 15

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));//오른쪽 정렬 버튼 패널
        addButton = new JButton("+ 포스트잇 붙이기");//붙이기 버튼
        refreshButton = new JButton("새로고침");//새로고침 버튼
        buttonPanel.add(addButton);//addButton을 buttonPanel에 추가
        buttonPanel.add(refreshButton);//refreshButton을 buttonPanel에 추가

        topPanel.add(titleLabel, BorderLayout.WEST);//titleLabel를 왼쪽에 붙임
        topPanel.add(buttonPanel, BorderLayout.EAST);//buttonPanel를 오른쪽에 붙임
        add(topPanel, BorderLayout.NORTH);//topPanel를 위쪽에 붙임

        cardArea = new JPanel(new GridLayout(0, 4, 10, 10));//카드 영역: 한 줄에 4장
        JPanel wrapper = new JPanel(new BorderLayout());//카드가 위쪽부터 쌓이게 감싸는 패널
        wrapper.add(cardArea, BorderLayout.NORTH);//cardArea를 위쪽에 붙임
        JScrollPane scrollPane = new JScrollPane(wrapper);//스크롤 영역
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);//마우스 휠 스크롤 속도
        add(scrollPane, BorderLayout.CENTER);//scrollPane를 가운데에 붙임

        infoLabel = new JLabel(" ");//아래쪽 안내 글자
        add(infoLabel, BorderLayout.SOUTH);//infoLabel를 아래쪽에 붙임

        addButton.addActionListener(this);//버튼을 누르면 이 객체의 actionPerformed()가 호출되도록 등록
        refreshButton.addActionListener(this);//버튼을 누르면 이 객체의 actionPerformed()가 호출되도록 등록

        reload();//처음 그리기

        refreshTimer = new Timer(REFRESH_MILLIS, this);//5초 타이머 생성 (5초마다 이 객체의 actionPerformed() 호출)
        refreshTimer.start();//타이머 시작
    }

    @Override//ActionListener 인터페이스의 메서드를 구현
    public void actionPerformed(ActionEvent e) {//버튼을 누르거나 타이머 시간이 되면 자동 호출
        Object source = e.getSource();//이벤트를 보낸 객체
        if (source == addButton) {//붙이기 버튼이면
            addPost();//포스트잇 붙이기
        } else if (source == refreshButton) {//새로고침 버튼이면
            reload();//다시 그리기
        } else if (source == refreshTimer) {//5초 타이머면
            if (isShowing()) {//이 탭이 보일 때만
                refreshIfChanged();//바뀐 게 있으면 다시 그리기
            }
        } else {//그 밖에는 카드 안의 좋아요·떼기 버튼 (actionCommand에 "like 글번호" / "delete 글번호"를 넣어 둠)
            String command = e.getActionCommand();//버튼에 넣어 둔 글자
            if (command.startsWith("like ")) {//"like "로 시작하면 좋아요 버튼
                int postId = Integer.parseInt(command.substring(5));//5번째 글자부터가 글 번호 → 정수로
                likePost(postId);//이 글 번호로 좋아요
            } else if (command.startsWith("delete ")) {//"delete "로 시작하면 떼기 버튼
                int postId = Integer.parseInt(command.substring(7));//7번째 글자부터가 글 번호 → 정수로
                deletePost(postId);//이 글 번호로 삭제
            }
        }
    }

    public void reload() {//무조건 다시 그리는 메서드
        lastSnapshot = "";//비교값을 지워서 반드시 다시 그리게 함
        refreshIfChanged();//비교 글자를 지웠으니 무조건 다시 그림
    }

    private void refreshIfChanged() {//바뀌었을 때만 다시 그리는 메서드
        try {//오류가 날 수 있는 코드 시작
            List<BoardPost> posts = BoardDAO.loadPosts(conn, teamId);//DB에서 포스트잇 목록 읽기

            StringBuffer snapshot = new StringBuffer();//목록 요약 글자를 만들 StringBuffer
            for (BoardPost post : posts) {//글을 하나씩 보며
                snapshot.append(post.getPostId()).append(':').append(post.getLikes()).append(',');//"글번호:좋아요,"를 이어 붙임
            }

            if (!snapshot.toString().equals(lastSnapshot)) {//지난번 요약과 다르면
                lastSnapshot = snapshot.toString();//요약 저장
                drawCards(posts);//바뀐 것이 있을 때만 다시 그린다
            }
            infoLabel.setText("포스트잇 " + posts.size() + "장  ·  "//장수와 기준 시각 표시
                    + TimeText.nowTime() + " 기준");//지금 시각 (시:분:초)

        } catch (SQLException e) {//DB 오류가 나면 여기로 옴
            infoLabel.setText("불러오기 실패: " + e.getMessage());//실패 안내 글자
        }
    }

    private void drawCards(List<BoardPost> posts) {//카드를 다시 그리는 메서드
        cardArea.removeAll();//기존 카드 모두 떼기

        if (posts.isEmpty()) {//글이 없으면
            cardArea.add(new JLabel("아직 포스트잇이 없습니다. 첫 아이디어를 붙여 보세요!"));//안내 글자 붙이기
        }

        for (BoardPost post : posts) {//글을 하나씩 꺼내서
            cardArea.add(makeCard(post));//카드를 만들어 붙임
        }

        cardArea.revalidate();//부품을 다시 배치
        cardArea.repaint();//화면을 다시 그림
    }

    private JPanel makeCard(BoardPost post) {//포스트잇 한 장(JPanel)을 만드는 메서드
        Color background = colorOf(post.getColor());//색 이름 → 실제 색

        JPanel card = new JPanel(new BorderLayout(3, 3));//카드 패널
        card.setBackground(background);//배경색 칠하기
        card.setBorder(BorderFactory.createCompoundBorder(//테두리 + 안쪽 여백을 겹쳐 설정
                BorderFactory.createLineBorder(background.darker()),//테두리
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));//안쪽 여백
        card.setPreferredSize(new Dimension(200, 170));//카드 크기 200x170

        JTextArea contentArea = new JTextArea(post.getContent());//내용 글자 영역
        contentArea.setEditable(false);//읽기 전용
        contentArea.setLineWrap(true);//자동 줄바꿈
        contentArea.setWrapStyleWord(true);//단어 단위로 줄바꿈
        contentArea.setOpaque(false);//배경을 카드 색으로 보이게
        contentArea.setFont(new Font("맑은 고딕", Font.PLAIN, 13));//글꼴
        card.add(contentArea, BorderLayout.CENTER);//contentArea를 가운데에 붙임

        JPanel bottom = new JPanel(new BorderLayout());//카드 아래쪽 패널
        bottom.setOpaque(false);//배경 투명 (카드 색이 보이게)

        String time = TimeText.monthDayMinute(post.getCreatedAt());//작성 시각 글자 (월-일 시:분)
        JLabel writerLabel = new JLabel(post.getWriterName() + " · " + time);//작성자 · 시각 글자
        writerLabel.setFont(new Font("맑은 고딕", Font.PLAIN, 11));//작은 글꼴
        bottom.add(writerLabel, BorderLayout.NORTH);//writerLabel를 위쪽에 붙임

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 3, 0));//버튼 패널 (오른쪽 정렬)
        buttons.setOpaque(false);//배경 투명

        JButton likeButton = new JButton("♥ " + post.getLikes());//좋아요 버튼 (현재 수 표시)
        likeButton.setActionCommand("like " + post.getPostId());//어느 글의 좋아요인지 알 수 있게 "like 글번호"를 넣어 둠
        likeButton.addActionListener(this);//버튼을 누르면 이 객체의 actionPerformed()가 호출되도록 등록
        buttons.add(likeButton);//likeButton를 buttons에 추가

        if (post.getUserId() == LoginUser.getUserId()) {//내가 쓴 글이면 (LoginUser: DB·공통 담당)
            JButton deleteButton = new JButton("떼기");//떼기 버튼
            deleteButton.setActionCommand("delete " + post.getPostId());//어느 글을 뗄지 알 수 있게 "delete 글번호"를 넣어 둠
            deleteButton.addActionListener(this);//버튼을 누르면 이 객체의 actionPerformed()가 호출되도록 등록
            buttons.add(deleteButton);//deleteButton를 buttons에 추가
        }

        bottom.add(buttons, BorderLayout.SOUTH);//buttons를 아래쪽에 붙임
        card.add(bottom, BorderLayout.SOUTH);//bottom를 아래쪽에 붙임

        return card;//완성된 카드 반환
    }

    private Color colorOf(String colorName) {//색 이름을 실제 색으로 바꾸는 메서드
        if ("분홍".equals(colorName)) {//분홍이면
            return new Color(248, 187, 208);//분홍 RGB
        } else if ("하늘".equals(colorName)) {//하늘이면
            return new Color(179, 229, 252);//하늘 RGB
        } else if ("연두".equals(colorName)) {//연두면
            return new Color(197, 225, 165);//연두 RGB
        }
        return new Color(255, 245, 157);//기본: 노랑
    }

    private void addPost() {//포스트잇 붙이기 메서드
        if (LoginUser.getUserId() == 0) {//로그인 정보가 없으면
            JOptionPane.showMessageDialog(this, "로그인 정보가 없어 글을 쓸 수 없습니다.");//안내
            return;//끝냄
        }

        JTextArea inputArea = new JTextArea(5, 25);//내용 입력칸 (5줄 25칸)
        inputArea.setLineWrap(true);//자동 줄바꿈
        JComboBox<String> colorBox = new JComboBox<>(BoardDAO.COLORS);//색 선택 상자 (BoardDAO.COLORS)

        JPanel panel = new JPanel(new BorderLayout(5, 5));//입력창 패널
        panel.add(new JLabel("내용 (500자 이내)"), BorderLayout.NORTH);//위쪽 안내 글자
        panel.add(new JScrollPane(inputArea), BorderLayout.CENTER);//가운데 입력칸
        JPanel colorPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));//색 선택 줄 패널
        colorPanel.add(new JLabel("색상"));//'색상' 글자
        colorPanel.add(colorBox);//색 선택 상자 추가
        panel.add(colorPanel, BorderLayout.SOUTH);//colorPanel를 아래쪽에 붙임

        int result = JOptionPane.showConfirmDialog(this, panel, "포스트잇 붙이기",//입력창 띄우기
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);//확인/취소, 아이콘 없음
        if (result != JOptionPane.OK_OPTION) {//확인이 아니면
            return;//끝냄
        }

        String content = inputArea.getText().trim();//입력한 내용 (앞뒤 공백 제거)
        if (content.isEmpty()) {//비었으면
            JOptionPane.showMessageDialog(this, "내용을 입력하세요.");//안내
            return;//끝냄
        }
        if (content.length() > 500) {//500자를 넘으면
            JOptionPane.showMessageDialog(this, "내용은 500자 이내로 입력하세요. (현재 " + content.length() + "자)");//안내
            return;//끝냄
        }

        try {//오류가 날 수 있는 코드 시작
            BoardDAO.insertPost(conn, teamId, LoginUser.getUserId(),//DB에 저장 (작성자는 로그인한 사람)
                    content, (String) colorBox.getSelectedItem());//내용과 고른 색
            reload();//다시 그리기
        } catch (SQLException e) {//DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "저장 실패: " + e.getMessage());//실패 안내
        }
    }

    private void likePost(int postId) {//좋아요 메서드
        try {//오류가 날 수 있는 코드 시작
            BoardDAO.likePost(conn, postId);//DB에서 좋아요 +1
            reload();//다시 그리기
        } catch (SQLException e) {//DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "좋아요 실패: " + e.getMessage());//실패 안내
        }
    }

    private void deletePost(int postId) {//포스트잇 떼기 메서드
        int answer = JOptionPane.showConfirmDialog(this, "이 포스트잇을 뗄까요?", "삭제 확인",//정말 뗄지 묻기
                JOptionPane.YES_NO_OPTION);//예/아니오 버튼
        if (answer != JOptionPane.YES_OPTION) {//예가 아니면
            return;//끝냄
        }

        try {//오류가 날 수 있는 코드 시작
            if (!BoardDAO.deletePost(conn, postId, LoginUser.getUserId())) {//삭제 시도: 본인 글이 아니면 false
                JOptionPane.showMessageDialog(this, "본인이 붙인 포스트잇만 뗄 수 있습니다.");//안내
            }
            reload();//다시 그리기
        } catch (SQLException e) {//DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "삭제 실패: " + e.getMessage());//실패 안내
        }
    }
}
