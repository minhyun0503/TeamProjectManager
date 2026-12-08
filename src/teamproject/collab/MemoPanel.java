package teamproject.collab;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import teamproject.common.LoginUser;

public class MemoPanel extends JPanel {

    private static final int SYNC_MILLIS = 3000;

    private final Connection conn;
    private final int teamId;

    private JTextArea memoArea;
    private JLabel statusLabel;
    private JLabel lastEditLabel;
    private Timer syncTimer;

    private int myVersion = 0;
    private boolean changed = false;
    private boolean loading = false;

    public MemoPanel(Connection conn, int teamId) {
        this.conn = conn;
        this.teamId = teamId;

        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel("팀 공동 메모장  ·  3초마다 자동 저장되고 팀원이 고친 내용이 바로 보입니다");
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 15));
        add(titleLabel, BorderLayout.NORTH);

        memoArea = new JTextArea();
        memoArea.setFont(new Font("맑은 고딕", Font.PLAIN, 14));
        memoArea.setLineWrap(true);
        memoArea.setWrapStyleWord(true);
        add(new JScrollPane(memoArea), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        JPanel labelPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusLabel = new JLabel("불러오는 중...");
        lastEditLabel = new JLabel("");
        labelPanel.add(statusLabel);
        labelPanel.add(new JLabel("|"));
        labelPanel.add(lastEditLabel);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveButton = new JButton("지금 저장");
        JButton reloadButton = new JButton("새로고침");
        buttonPanel.add(saveButton);
        buttonPanel.add(reloadButton);

        bottomPanel.add(labelPanel, BorderLayout.WEST);
        bottomPanel.add(buttonPanel, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);

        memoArea.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { markChanged(); }
            public void removeUpdate(DocumentEvent e) { markChanged(); }
            public void changedUpdate(DocumentEvent e) { markChanged(); }
        });

        saveButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sync();
            }
        });
        reloadButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                reload();
            }
        });

        reload();
        // 흐름 [메모 1] 3초마다 actionPerformed() → sync()
        syncTimer = new Timer(SYNC_MILLIS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    sync();
                }
            }
        });
        syncTimer.start();
    }

    private void markChanged() {
        if (loading) {
            return;
        }
        changed = true;
        statusLabel.setText("수정 중... (곧 자동 저장)");
    }

    public void reload() {
        if (changed) {
            sync();
            return;
        }
        try {
            MemoDAO.MemoInfo memo = MemoDAO.loadMemo(conn, teamId);
            showMemo(memo);
            statusLabel.setText("최신 내용입니다");
        } catch (SQLException e) {
            statusLabel.setText("불러오기 실패: " + e.getMessage());
        }
    }

    // 흐름 [메모 2] 고친 게 있으면 saveMyMemo(), 없으면 checkOtherChanges()
    private void sync() {
        try {
            if (changed) {
                saveMyMemo();
            } else {
                checkOtherChanges();
            }
        } catch (SQLException e) {
            statusLabel.setText("DB 연결 오류: " + e.getMessage());
        }
    }

    private void saveMyMemo() throws SQLException {
        String text = memoArea.getText();
        // 흐름 [메모 3] 내 version 번호를 같이 보내 저장 → MemoDAO.saveMemo()
        boolean saved = MemoDAO.saveMemo(conn, teamId, text, myVersion, LoginUser.getUserId());

        if (saved) {
            myVersion++;
            changed = false;
            statusLabel.setText("저장됨 (" + formatTime(new Date()) + ")");
            lastEditLabel.setText("마지막 수정: " + LoginUser.getName() + " · " + formatTime(new Date()));
        } else {
            handleConflict(text);
        }
    }

    // 흐름 [메모 6] DB 메모를 읽어 번호가 다르면 showMemo()로 화면 갱신
    private void checkOtherChanges() throws SQLException {
        MemoDAO.MemoInfo memo = MemoDAO.loadMemo(conn, teamId);

        if (memo.getVersion() != myVersion) {
            showMemo(memo);
            statusLabel.setText("팀원이 수정한 내용을 불러왔습니다");
        }
    }

    // 흐름 [메모 5] 저장이 겹치면 어느 내용을 남길지 물어봄
    private void handleConflict(String myText) throws SQLException {
        syncTimer.stop();

        MemoDAO.MemoInfo latest = MemoDAO.loadMemo(conn, teamId);
        String who = (latest.getUpdatedByName() == null) ? "다른 팀원" : latest.getUpdatedByName();

        String[] options = {"내 내용으로 덮어쓰기", "팀원 내용 불러오기"};
        int choice = JOptionPane.showOptionDialog(this,
                who + "님이 방금 메모를 먼저 저장했습니다.\n어떤 내용을 남길까요?",
                "메모 저장 충돌",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, options, options[1]);

        if (choice == 0) {
            myVersion = latest.getVersion();
            if (MemoDAO.saveMemo(conn, teamId, myText, myVersion, LoginUser.getUserId())) {
                myVersion++;
                changed = false;
                statusLabel.setText("내 내용으로 저장했습니다");
            } else {
                statusLabel.setText("다시 충돌했습니다. 잠시 후 다시 시도합니다");
            }
        } else if (choice == 1) {
            showMemo(latest);
            statusLabel.setText("팀원 내용을 불러왔습니다");
        } else {
            statusLabel.setText("선택을 취소했습니다 (내 글은 그대로)");
        }

        syncTimer.start();
    }

    private void showMemo(MemoDAO.MemoInfo memo) {
        int caret = memoArea.getCaretPosition();

        loading = true;
        memoArea.setText(memo.getContent());
        loading = false;

        memoArea.setCaretPosition(Math.min(caret, memoArea.getText().length()));

        myVersion = memo.getVersion();
        changed = false;

        if (memo.getUpdatedAt() == null) {
            lastEditLabel.setText("아직 저장된 메모가 없습니다");
        } else {
            String who = (memo.getUpdatedByName() == null) ? "알 수 없음" : memo.getUpdatedByName();
            lastEditLabel.setText("마지막 수정: " + who + " · " + formatTime(memo.getUpdatedAt()));
        }
    }

    private String formatTime(Date date) {
        return new SimpleDateFormat("MM-dd HH:mm:ss").format(date);
    }
}
