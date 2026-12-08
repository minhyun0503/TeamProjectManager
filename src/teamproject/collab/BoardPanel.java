package teamproject.collab;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Timer;
import teamproject.common.LoginUser;

public class BoardPanel extends JPanel {

    private static final int REFRESH_MILLIS = 5000;

    private final Connection conn;
    private final int teamId;

    private JPanel cardArea;
    private JLabel infoLabel;
    private String lastSnapshot = "";

    public BoardPanel(Connection conn, int teamId) {
        this.conn = conn;
        this.teamId = teamId;

        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topPanel = new JPanel(new BorderLayout());
        JLabel titleLabel = new JLabel("아이디어 보드  ·  자유롭게 포스트잇을 붙여 의견을 나눠요");
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 15));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton addButton = new JButton("+ 포스트잇 붙이기");
        JButton refreshButton = new JButton("새로고침");
        buttonPanel.add(addButton);
        buttonPanel.add(refreshButton);

        topPanel.add(titleLabel, BorderLayout.WEST);
        topPanel.add(buttonPanel, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        cardArea = new JPanel(new GridLayout(0, 4, 10, 10));
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(cardArea, BorderLayout.NORTH);
        JScrollPane scrollPane = new JScrollPane(wrapper);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        infoLabel = new JLabel(" ");
        add(infoLabel, BorderLayout.SOUTH);

        addButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // 흐름 [보드 1] [포스트잇 붙이기] 버튼 → addPost()
                addPost();
            }
        });
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                reload();
            }
        });

        reload();

        // 흐름 [보드 3] 5초마다 refreshIfChanged()
        Timer refreshTimer = new Timer(REFRESH_MILLIS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    refreshIfChanged();
                }
            }
        });
        refreshTimer.start();
    }

    public void reload() {
        lastSnapshot = "";
        refreshIfChanged();
    }

    // 흐름 [보드 4] 목록 읽기 → 요약 글자 비교 → 바뀌었으면 drawCards()
    private void refreshIfChanged() {
        try {
            List<BoardDAO.Post> posts = BoardDAO.loadPosts(conn, teamId);

            StringBuilder snapshot = new StringBuilder();
            for (BoardDAO.Post post : posts) {
                snapshot.append(post.getPostId()).append(':').append(post.getLikes()).append(',');
            }

            if (!snapshot.toString().equals(lastSnapshot)) {
                lastSnapshot = snapshot.toString();
                drawCards(posts);
            }
            infoLabel.setText("포스트잇 " + posts.size() + "장  ·  "
                    + new SimpleDateFormat("HH:mm:ss").format(new java.util.Date()) + " 기준");

        } catch (SQLException e) {
            infoLabel.setText("불러오기 실패: " + e.getMessage());
        }
    }

    private void drawCards(List<BoardDAO.Post> posts) {
        cardArea.removeAll();

        if (posts.isEmpty()) {
            cardArea.add(new JLabel("아직 포스트잇이 없습니다. 첫 아이디어를 붙여 보세요!"));
        }

        for (BoardDAO.Post post : posts) {
            cardArea.add(makeCard(post));
        }

        cardArea.revalidate();
        cardArea.repaint();
    }

    // 흐름 [보드 5] drawCards()가 글마다 makeCard()로 카드 JPanel을 만듦
    private JPanel makeCard(BoardDAO.Post post) {
        Color background = colorOf(post.getColor());

        JPanel card = new JPanel(new BorderLayout(3, 3));
        card.setBackground(background);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(background.darker()),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        card.setPreferredSize(new Dimension(200, 170));

        JTextArea contentArea = new JTextArea(post.getContent());
        contentArea.setEditable(false);
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);
        contentArea.setOpaque(false);
        contentArea.setFont(new Font("맑은 고딕", Font.PLAIN, 13));
        card.add(contentArea, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);

        String time = new SimpleDateFormat("MM-dd HH:mm").format(post.getCreatedAt());
        JLabel writerLabel = new JLabel(post.getWriterName() + " · " + time);
        writerLabel.setFont(new Font("맑은 고딕", Font.PLAIN, 11));
        bottom.add(writerLabel, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 3, 0));
        buttons.setOpaque(false);

        JButton likeButton = new JButton("♥ " + post.getLikes());
        likeButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                likePost(post.getPostId());
            }
        });
        buttons.add(likeButton);

        if (post.getUserId() == LoginUser.getUserId()) {
            JButton deleteButton = new JButton("떼기");
            deleteButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    deletePost(post.getPostId());
                }
            });
            buttons.add(deleteButton);
        }

        bottom.add(buttons, BorderLayout.SOUTH);
        card.add(bottom, BorderLayout.SOUTH);

        return card;
    }

    private Color colorOf(String colorName) {
        if ("분홍".equals(colorName)) {
            return new Color(248, 187, 208);
        } else if ("하늘".equals(colorName)) {
            return new Color(179, 229, 252);
        } else if ("연두".equals(colorName)) {
            return new Color(197, 225, 165);
        }
        return new Color(255, 245, 157);
    }

    private void addPost() {
        if (LoginUser.getUserId() == 0) {
            JOptionPane.showMessageDialog(this, "로그인 정보가 없어 글을 쓸 수 없습니다.");
            return;
        }

        JTextArea inputArea = new JTextArea(5, 25);
        inputArea.setLineWrap(true);
        JComboBox<String> colorBox = new JComboBox<>(BoardDAO.COLORS);

        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.add(new JLabel("내용 (500자 이내)"), BorderLayout.NORTH);
        panel.add(new JScrollPane(inputArea), BorderLayout.CENTER);
        JPanel colorPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        colorPanel.add(new JLabel("색상"));
        colorPanel.add(colorBox);
        panel.add(colorPanel, BorderLayout.SOUTH);

        int result = JOptionPane.showConfirmDialog(this, panel, "포스트잇 붙이기",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String content = inputArea.getText().trim();
        if (content.isEmpty()) {
            JOptionPane.showMessageDialog(this, "내용을 입력하세요.");
            return;
        }
        if (content.length() > 500) {
            JOptionPane.showMessageDialog(this, "내용은 500자 이내로 입력하세요. (현재 " + content.length() + "자)");
            return;
        }

        try {
            // 흐름 [보드 2] DB에 INSERT → BoardDAO.insertPost(), 그다음 reload()
            BoardDAO.insertPost(conn, teamId, LoginUser.getUserId(),
                    content, (String) colorBox.getSelectedItem());
            reload();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "저장 실패: " + e.getMessage());
        }
    }

    private void likePost(int postId) {
        try {
            BoardDAO.likePost(conn, postId);
            reload();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "좋아요 실패: " + e.getMessage());
        }
    }

    private void deletePost(int postId) {
        int answer = JOptionPane.showConfirmDialog(this, "이 포스트잇을 뗄까요?", "삭제 확인",
                JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (!BoardDAO.deletePost(conn, postId, LoginUser.getUserId())) {
                JOptionPane.showMessageDialog(this, "본인이 붙인 포스트잇만 뗄 수 있습니다.");
            }
            reload();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "삭제 실패: " + e.getMessage());
        }
    }
}
