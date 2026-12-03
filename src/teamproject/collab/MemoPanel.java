package teamproject.collab; // 이 파일이 속한 패키지

import java.awt.BorderLayout; // BorderLayout: 위·아래·좌·우·가운데 배치
import java.awt.FlowLayout; // FlowLayout: 한 줄로 차례대로 배치
import java.awt.Font; // Font: 글꼴
import java.awt.event.ActionEvent; // ActionEvent: 버튼 클릭 이벤트
import java.awt.event.ActionListener; // ActionListener: 버튼 클릭을 감지하는 인터페이스
import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.text.SimpleDateFormat; // SimpleDateFormat: 날짜를 글자로 바꾸는 클래스
import java.util.Date; // Date: 날짜 값

import javax.swing.BorderFactory; // BorderFactory: 테두리·여백 만들기
import javax.swing.JButton; // JButton: 버튼
import javax.swing.JLabel; // JLabel: 글자 표시
import javax.swing.JOptionPane; // JOptionPane: 팝업 창
import javax.swing.JPanel; // JPanel: 부품을 담는 판
import javax.swing.JScrollPane; // JScrollPane: 스크롤 영역
import javax.swing.JTextArea; // JTextArea: 여러 줄 입력칸
import javax.swing.Timer; // Timer: 정해진 간격마다 실행하는 스윙 타이머
import javax.swing.event.DocumentEvent; // DocumentEvent: 글자 변경 이벤트
import javax.swing.event.DocumentListener; // DocumentListener: 글자 변경을 감지하는 인터페이스
import teamproject.common.LoginUser; // DB·공통 담당 LoginUser 클래스를 쓰려고 가져옴

// 팀 공동 메모장 화면 (구글 문서 · 실시간 메모장처럼 여러 명이 같은 메모를 함께 씀)
//
// 동작 방식 (3초마다 한 번씩 sync() 실행)
//  - 내가 고친 내용이 있으면 → 자동 저장
//  - 고친 내용이 없으면       → DB를 확인해서 다른 팀원이 바꾼 내용을 불러옴
//  - 두 사람이 동시에 고쳐서 저장이 겹치면 → 어느 내용을 남길지 물어봄
public class MemoPanel extends JPanel { // JPanel을 상속한 팀 메모장 화면

    private static final int SYNC_MILLIS = 3000; // 동기화 간격: 3초

    private final Connection conn; // DB 연결
    private final int teamId; // 팀 번호

    private JTextArea memoArea;     // 메모 입력칸
    private JLabel statusLabel;     // 저장 상태 안내
    private JLabel lastEditLabel;   // 마지막 수정자 · 시각
    // javax.swing.Timer: 정해진 간격마다 actionPerformed()를 불러 주는 스윙 부품 (쓰레드를 직접 만들지 않음)
    private Timer syncTimer;        // 3초마다 sync()를 부르는 타이머

    private int myVersion = 0;      // 내가 마지막으로 불러온(저장한) 메모 번호
    private boolean changed = false; // 저장하지 않은 수정 내용이 있는지
    private boolean loading = false; // 프로그램이 글을 채우는 중인지 (사용자 입력과 구분)

    public MemoPanel(Connection conn, int teamId) { // 메모장 생성자
        this.conn = conn; // 받은 DB 연결를 필드에 저장
        this.teamId = teamId; // 받은 팀 번호를 필드에 저장

        setLayout(new BorderLayout(5, 5)); // 바깥 배치 (간격 5)
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10)); // 가장자리 여백 10

        // ── 위쪽: 제목과 안내 ──
        JLabel titleLabel = new JLabel("팀 공동 메모장  ·  3초마다 자동 저장되고 팀원이 고친 내용이 바로 보입니다"); // 위쪽 제목 글자
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 15)); // 글꼴: 맑은 고딕, 굵게, 15
        add(titleLabel, BorderLayout.NORTH); // titleLabel를 위쪽에 붙임

        // ── 가운데: 메모 입력칸 ──
        memoArea = new JTextArea(); // 메모 입력칸 생성
        memoArea.setFont(new Font("맑은 고딕", Font.PLAIN, 14)); // 입력칸 글꼴
        memoArea.setLineWrap(true);       // 글이 길면 자동 줄바꿈
        memoArea.setWrapStyleWord(true);  // 단어 단위로 줄바꿈
        add(new JScrollPane(memoArea), BorderLayout.CENTER); // 입력칸을 스크롤 영역에 넣어 가운데에 붙임

        // ── 아래쪽: 상태 글자와 버튼 ──
        JPanel bottomPanel = new JPanel(new BorderLayout()); // 아래쪽 전체 패널
        JPanel labelPanel = new JPanel(new FlowLayout(FlowLayout.LEFT)); // 왼쪽 정렬 글자 패널
        statusLabel = new JLabel("불러오는 중..."); // 저장 상태 글자
        lastEditLabel = new JLabel(""); // 마지막 수정자 글자
        labelPanel.add(statusLabel); // 상태 글자 추가
        labelPanel.add(new JLabel("|")); // 구분선 글자 추가
        labelPanel.add(lastEditLabel); // 수정자 글자 추가

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT)); // 오른쪽 정렬 버튼 패널
        JButton saveButton = new JButton("지금 저장"); // 지금 저장 버튼
        JButton reloadButton = new JButton("새로고침"); // 새로고침 버튼
        buttonPanel.add(saveButton); // saveButton를 buttonPanel에 추가
        buttonPanel.add(reloadButton); // reloadButton를 buttonPanel에 추가

        bottomPanel.add(labelPanel, BorderLayout.WEST); // labelPanel를 왼쪽에 붙임
        bottomPanel.add(buttonPanel, BorderLayout.EAST); // buttonPanel를 오른쪽에 붙임
        add(bottomPanel, BorderLayout.SOUTH); // bottomPanel를 아래쪽에 붙임

        // 글자를 입력하거나 지우면 "수정됨"으로 표시
        // DocumentListener: 입력칸의 글자가 바뀔 때 자동으로 호출되는 메서드 3개를 가진 인터페이스 (익명 클래스로 구현)
        memoArea.getDocument().addDocumentListener(new DocumentListener() { // 글자 변경 리스너 등록 (익명 클래스)
            public void insertUpdate(DocumentEvent e) { markChanged(); } // 글자가 들어오면 수정 표시
            public void removeUpdate(DocumentEvent e) { markChanged(); } // 글자가 지워지면 수정 표시
            public void changedUpdate(DocumentEvent e) { markChanged(); } // 글자 모양이 바뀌면 수정 표시
        });

        // 버튼을 누르면 자바가 actionPerformed()를 자동으로 호출한다 (익명 클래스로 ActionListener 구현)
        saveButton.addActionListener(new ActionListener() { // 저장 버튼 리스너 (익명 클래스)
            @Override
            public void actionPerformed(ActionEvent e) { // 버튼을 누르면 자동 호출
                sync(); // 바로 저장/동기화
            }
        });
        reloadButton.addActionListener(new ActionListener() { // 새로고침 버튼 리스너 (익명 클래스)
            @Override
            public void actionPerformed(ActionEvent e) { // 버튼을 누르면 자동 호출
                reload(); // 다시 불러오기
            }
        });

        // 처음 한 번 불러오고, 3초마다 sync() 실행
        reload(); // 처음 한 번 불러오기
        // Timer도 버튼처럼 ActionListener를 받는다. 3초가 지날 때마다 actionPerformed()가 호출된다.
        // 흐름 [메모 1] 3초마다 actionPerformed() → sync()
        syncTimer = new Timer(SYNC_MILLIS, new ActionListener() { // 3초 타이머 생성 (익명 클래스)
            @Override
            public void actionPerformed(ActionEvent e) { // 3초마다 자동 호출
                // 다른 탭을 보고 있을 때는 DB에 묻지 않는다 (불필요한 접속 줄이기)
                if (isShowing()) { // 이 탭이 화면에 보일 때만
                    sync(); // 저장/동기화
                }
            }
        });
        syncTimer.start(); // 타이머 시작
    }

    // 사용자가 글을 바꿨을 때 호출 (프로그램이 채우는 중이면 무시)
    private void markChanged() { // 사용자가 글을 바꿨을 때 메서드
        if (loading) { // 프로그램이 글을 채우는 중이면
            return; // 무시
        }
        changed = true; // 수정했다고 표시
        statusLabel.setText("수정 중... (곧 자동 저장)"); // 상태 글자 변경
    }

    // 탭을 열었을 때 MainFrame에서도 호출한다
    public void reload() { // 메모를 다시 불러오는 메서드
        // [새로고침 수정] 아직 저장 안 한 글이 있으면 덮어쓰지 말고 먼저 저장한다.
        // (입력 후 3초 안에 새로고침을 누르거나 다른 탭에 다녀오면 쓴 글이 사라지던 문제)
        if (changed) { // 저장 안 한 수정이 있으면
            sync(); // 먼저 저장
            return; // 끝냄
        }
        try { // 오류가 날 수 있는 코드 시작
            MemoDAO.MemoInfo memo = MemoDAO.loadMemo(conn, teamId); // DB에서 메모 읽기
            showMemo(memo); // 화면에 보여 주기
            statusLabel.setText("최신 내용입니다"); // 상태 글자
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            statusLabel.setText("불러오기 실패: " + e.getMessage()); // 실패 안내 글자
        }
    }

    // 3초마다 실행: 저장하거나, 다른 사람이 바꾼 내용을 불러온다
    // 흐름 [메모 2] 고친 게 있으면 saveMyMemo(), 없으면 checkOtherChanges()
    private void sync() { // 3초마다 실행되는 동기화 메서드
        try { // 오류가 날 수 있는 코드 시작
            if (changed) { // 내가 고친 게 있으면
                saveMyMemo(); // 내 메모 저장
            } else {
                checkOtherChanges(); // 없으면 팀원이 바꿨는지 확인
            }
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            statusLabel.setText("DB 연결 오류: " + e.getMessage()); // 오류 안내 글자
        }
    }

    // 내 메모 저장
    private void saveMyMemo() throws SQLException { // 내 메모 저장 메서드
        String text = memoArea.getText(); // 입력칸의 글 전체
        // 흐름 [메모 3] 내 version 번호를 같이 보내 저장 → MemoDAO.saveMemo()
        boolean saved = MemoDAO.saveMemo(conn, teamId, text, myVersion, LoginUser.getUserId()); // 내 번호(myVersion)와 함께 저장 요청 (LoginUser: DB·공통 담당)

        if (saved) { // 저장 성공이면
            myVersion++;     // DB 번호도 1 올라갔으므로 나도 맞춘다
            changed = false; // 수정 표시 지우기
            statusLabel.setText("저장됨 (" + formatTime(new Date()) + ")"); // 저장 시각 표시
            lastEditLabel.setText("마지막 수정: " + LoginUser.getName() + " · " + formatTime(new Date())); // 마지막 수정자를 나로 표시
        } else {
            // 내가 불러온 뒤에 다른 팀원이 먼저 저장했다
            handleConflict(text); // 실패: 다른 팀원이 먼저 저장함 → 충돌 처리
        }
    }

    // 다른 팀원이 저장한 새 내용이 있는지 확인
    // 흐름 [메모 6] DB 메모를 읽어 번호가 다르면 showMemo()로 화면 갱신
    private void checkOtherChanges() throws SQLException { // 팀원이 바꿨는지 확인하는 메서드
        MemoDAO.MemoInfo memo = MemoDAO.loadMemo(conn, teamId); // DB에서 메모 읽기

        if (memo.getVersion() != myVersion) { // 번호가 내 번호와 다르면
            showMemo(memo); // 새 내용 보여 주기
            statusLabel.setText("팀원이 수정한 내용을 불러왔습니다"); // 상태 글자
        }
    }

    // 저장이 겹쳤을 때: 어떤 내용을 남길지 사용자에게 묻는다
    // 흐름 [메모 5] 저장이 겹치면 어느 내용을 남길지 물어봄
    private void handleConflict(String myText) throws SQLException { // 저장 충돌 처리 메서드
        syncTimer.stop(); // 물어보는 동안 타이머가 또 실행되지 않게 잠시 멈춤

        MemoDAO.MemoInfo latest = MemoDAO.loadMemo(conn, teamId); // 최신 메모 읽기
        String who = (latest.getUpdatedByName() == null) ? "다른 팀원" : latest.getUpdatedByName(); // 먼저 저장한 사람 이름 (없으면 '다른 팀원')

        String[] options = {"내 내용으로 덮어쓰기", "팀원 내용 불러오기"}; // 선택 버튼 글자 2개
        int choice = JOptionPane.showOptionDialog(this, // 선택 팝업 띄우기 (누른 버튼 번호 반환)
                who + "님이 방금 메모를 먼저 저장했습니다.\n어떤 내용을 남길까요?", // 안내 글자
                "메모 저장 충돌", // 팝업 제목
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, // 버튼 종류와 경고 아이콘
                null, options, options[1]); // 아이콘 없음, 버튼 목록, 기본 선택은 1번

        if (choice == 0) { // 0번(내 내용으로 덮어쓰기)을 골랐으면
            // 최신 번호로 맞춘 뒤 내 글로 다시 저장
            myVersion = latest.getVersion(); // 최신 번호로 맞춤
            if (MemoDAO.saveMemo(conn, teamId, myText, myVersion, LoginUser.getUserId())) { // 다시 저장 시도
                myVersion++; // 번호 +1
                changed = false; // 수정 표시 지우기
                statusLabel.setText("내 내용으로 저장했습니다"); // 상태 글자
            } else { // 그 사이 팀원이 또 저장해서 다시 실패했으면
                statusLabel.setText("다시 충돌했습니다. 잠시 후 다시 시도합니다"); // 재충돌 안내 (내 글은 그대로)
            }
        } else if (choice == 1) { // 1번(팀원 내용 불러오기)을 골랐을 때만
            // 팀원 내용을 보여준다 (내가 쓴 글은 사라짐)
            showMemo(latest); // 팀원 내용 보여 주기
            statusLabel.setText("팀원 내용을 불러왔습니다"); // 상태 글자
        } else { // X로 창을 닫았으면(choice가 -1)
            statusLabel.setText("선택을 취소했습니다 (내 글은 그대로)"); // 아무것도 바꾸지 않고 안내만
        }

        syncTimer.start(); // 타이머 다시 시작
    }

    // DB에서 읽은 메모를 화면에 보여준다
    private void showMemo(MemoDAO.MemoInfo memo) { // 메모를 화면에 보여 주는 메서드
        int caret = memoArea.getCaretPosition(); // 커서 위치 기억

        loading = true;                          // 아래 setText는 사용자 입력이 아님
        memoArea.setText(memo.getContent()); // 입력칸에 내용 넣기
        loading = false; // 채우기 끝

        // 커서를 원래 자리 근처로 돌려놓기 (글이 짧아졌으면 맨 끝)
        memoArea.setCaretPosition(Math.min(caret, memoArea.getText().length())); // 커서를 원래 자리로 (글이 짧아졌으면 끝으로)

        myVersion = memo.getVersion(); // 번호 맞추기
        changed = false; // 수정 표시 지우기

        if (memo.getUpdatedAt() == null) { // 저장된 적이 없으면
            lastEditLabel.setText("아직 저장된 메모가 없습니다"); // 안내 글자
        } else {
            String who = (memo.getUpdatedByName() == null) ? "알 수 없음" : memo.getUpdatedByName(); // 저장한 사람 이름 (없으면 '알 수 없음')
            lastEditLabel.setText("마지막 수정: " + who + " · " + formatTime(memo.getUpdatedAt())); // 마지막 수정자와 시각 표시
        }
    }

    // 날짜를 "11-26 14:05:30" 모양 글자로 바꾼다
    // SimpleDateFormat(java.text): 날짜를 원하는 모양의 글자로 바꿔 주는 자바 클래스 (MM=월, dd=일, HH=시, mm=분, ss=초)
    private String formatTime(Date date) { // 날짜를 글자로 바꾸는 메서드
        return new SimpleDateFormat("MM-dd HH:mm:ss").format(date); // 월-일 시:분:초 모양으로
    }
}
