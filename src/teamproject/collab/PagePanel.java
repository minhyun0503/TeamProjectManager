package teamproject.collab;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import teamproject.common.LoginUser;

public class PagePanel extends JPanel {

    private static final String[] TEMPLATE_NAMES = {"빈 페이지", "회의록", "발표 준비", "할 일 체크리스트"};

    private final Connection conn;
    private final int teamId;

    private DefaultListModel<PageDAO.PageItem> listModel;
    private JList<PageDAO.PageItem> pageList;
    private JTextField titleField;
    private JTextArea contentArea;
    private JLabel infoLabel;

    private int currentPageId = 0;
    private boolean changed = false;
    private boolean loading = false;
    private boolean selecting = false;

    public PagePanel(Connection conn, int teamId) {
        this.conn = conn;
        this.teamId = teamId;

        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        listModel = new DefaultListModel<>();
        pageList = new JList<>(listModel);
        pageList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        pageList.setFont(new Font("맑은 고딕", Font.PLAIN, 13));

        JPanel leftButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton newButton = new JButton("+ 새 페이지");
        JButton deleteButton = new JButton("삭제");
        JButton refreshButton = new JButton("새로고침");
        leftButtons.add(newButton);
        leftButtons.add(deleteButton);
        leftButtons.add(refreshButton);

        JPanel leftPanel = new JPanel(new BorderLayout(5, 5));
        leftPanel.add(new JLabel("페이지 목록"), BorderLayout.NORTH);
        leftPanel.add(new JScrollPane(pageList), BorderLayout.CENTER);
        leftPanel.add(leftButtons, BorderLayout.SOUTH);

        titleField = new JTextField();
        titleField.setFont(new Font("맑은 고딕", Font.BOLD, 18));

        contentArea = new JTextArea();
        contentArea.setFont(new Font("맑은 고딕", Font.PLAIN, 14));
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);

        JButton saveButton = new JButton("저장");
        infoLabel = new JLabel("왼쪽에서 페이지를 고르거나 새 페이지를 만드세요.");

        JPanel rightBottom = new JPanel(new BorderLayout());
        rightBottom.add(infoLabel, BorderLayout.WEST);
        rightBottom.add(saveButton, BorderLayout.EAST);

        JPanel rightPanel = new JPanel(new BorderLayout(5, 5));
        rightPanel.add(titleField, BorderLayout.NORTH);
        rightPanel.add(new JScrollPane(contentArea), BorderLayout.CENTER);
        rightPanel.add(rightBottom, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
        splitPane.setDividerLocation(220);
        add(splitPane, BorderLayout.CENTER);

        DocumentListener changeListener = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { markChanged(); }
            public void removeUpdate(DocumentEvent e) { markChanged(); }
            public void changedUpdate(DocumentEvent e) { markChanged(); }
        };
        titleField.getDocument().addDocumentListener(changeListener);
        contentArea.getDocument().addDocumentListener(changeListener);

        pageList.addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting() && !selecting) {
                    openSelectedPage();
                }
            }
        });

        newButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // 흐름 [문서 1] [+ 새 페이지] 버튼 → newPage()
                newPage();
            }
        });
        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deletePage();
            }
        });
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                reload();
            }
        });
        saveButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // 흐름 [문서 4] [저장] 버튼 → savePage() → PageDAO.updatePage()
                savePage();
            }
        });

        setEditorEnabled(false);
        reload();
    }

    public void reload() {
        try {
            List<PageDAO.PageItem> pages = PageDAO.listPages(conn, teamId);

            selecting = true;
            listModel.clear();
            for (PageDAO.PageItem item : pages) {
                listModel.addElement(item);
            }
            selectInList(currentPageId);
            selecting = false;

            if (currentPageId != 0 && !changed) {
                refreshOpenPage();
            }

        } catch (SQLException e) {
            selecting = false;
            JOptionPane.showMessageDialog(this, "페이지 목록 불러오기 실패: " + e.getMessage());
        }
    }

    private void openSelectedPage() {
        PageDAO.PageItem item = pageList.getSelectedValue();
        if (item == null || item.getPageId() == currentPageId) {
            return;
        }

        if (!askSaveIfChanged()) {
            selecting = true;
            selectInList(currentPageId);
            selecting = false;
            return;
        }

        openPage(item.getPageId());
    }

    // 흐름 [문서 3] PageDAO.findPage()로 읽어 제목·본문을 채움
    private void openPage(int pageId) {
        try {
            PageDAO.PageInfo page = PageDAO.findPage(conn, pageId);
            if (page == null) {
                JOptionPane.showMessageDialog(this, "다른 팀원이 삭제한 페이지입니다.");
                currentPageId = 0;
                reload();
                return;
            }

            loading = true;
            titleField.setText(page.getTitle());
            contentArea.setText(page.getContent());
            contentArea.setCaretPosition(0);
            loading = false;

            currentPageId = page.getPageId();
            changed = false;
            setEditorEnabled(true);
            showInfo(page);

        } catch (SQLException e) {
            loading = false;
            JOptionPane.showMessageDialog(this, "페이지 열기 실패: " + e.getMessage());
        }
    }

    private void refreshOpenPage() throws SQLException {
        PageDAO.PageInfo page = PageDAO.findPage(conn, currentPageId);
        if (page == null) {
            clearEditor();
            JOptionPane.showMessageDialog(this, "보고 있던 페이지를 다른 팀원이 삭제했습니다.");
            return;
        }

        String content = (page.getContent() == null) ? "" : page.getContent();
        if (!page.getTitle().equals(titleField.getText()) || !content.equals(contentArea.getText())) {
            int caret = contentArea.getCaretPosition();
            loading = true;
            titleField.setText(page.getTitle());
            contentArea.setText(content);
            loading = false;
            contentArea.setCaretPosition(Math.min(caret, content.length()));
        }
        showInfo(page);
    }

    private void newPage() {
        if (!askSaveIfChanged()) {
            return;
        }

        String choice = (String) JOptionPane.showInputDialog(this, "어떤 서식으로 만들까요?", "새 페이지",
                JOptionPane.PLAIN_MESSAGE, null, TEMPLATE_NAMES, TEMPLATE_NAMES[0]);
        if (choice == null) {
            return;
        }

        String title = choice.equals("빈 페이지") ? "제목 없음" : choice + " (" + LocalDate.now() + ")";

        try {
            // 흐름 [문서 2] DB에 INSERT하고 새 번호를 돌려받음 → PageDAO.insertPage(), 그다음 openPage()
            int newId = PageDAO.insertPage(conn, teamId, title, templateText(choice), LoginUser.getUserId());
            currentPageId = newId;
            reload();
            openPage(newId);
            titleField.requestFocus();
            titleField.selectAll();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "페이지 만들기 실패: " + e.getMessage());
        }
    }

    private void savePage() {
        if (currentPageId == 0) {
            return;
        }

        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "제목을 입력하세요.");
            return;
        }
        if (title.length() > 100) {
            JOptionPane.showMessageDialog(this, "제목은 100자 이내로 입력하세요.");
            return;
        }

        try {
            boolean updated = PageDAO.updatePage(conn, currentPageId, title, contentArea.getText(), LoginUser.getUserId());
            if (!updated) {
                JOptionPane.showMessageDialog(this, "다른 팀원이 삭제한 페이지라 저장하지 못했습니다");
                return;
            }
            changed = false;
            reload();
            PageDAO.PageInfo page = PageDAO.findPage(conn, currentPageId);
            if (page != null) {
                showInfo(page);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "저장 실패: " + e.getMessage());
        }
    }

    private void deletePage() {
        if (currentPageId == 0) {
            JOptionPane.showMessageDialog(this, "삭제할 페이지를 먼저 고르세요.");
            return;
        }

        int answer = JOptionPane.showConfirmDialog(this,
                "\"" + titleField.getText() + "\" 페이지를 삭제할까요?\n삭제하면 되돌릴 수 없습니다.",
                "삭제 확인", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            PageDAO.deletePage(conn, currentPageId);
            clearEditor();
            reload();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "삭제 실패: " + e.getMessage());
        }
    }

    private boolean askSaveIfChanged() {
        if (!changed || currentPageId == 0) {
            return true;
        }

        int answer = JOptionPane.showConfirmDialog(this,
                "저장하지 않은 내용이 있습니다. 저장할까요?", "저장 확인",
                JOptionPane.YES_NO_CANCEL_OPTION);

        if (answer == JOptionPane.YES_OPTION) {
            savePage();
            return !changed;
        }
        if (answer == JOptionPane.NO_OPTION) {
            changed = false;
            return true;
        }
        return false;
    }

    private void markChanged() {
        if (loading || currentPageId == 0) {
            return;
        }
        changed = true;
        infoLabel.setText("수정 중... (저장 버튼을 눌러 주세요)");
    }

    private void clearEditor() {
        loading = true;
        titleField.setText("");
        contentArea.setText("");
        loading = false;

        currentPageId = 0;
        changed = false;
        setEditorEnabled(false);
        infoLabel.setText("왼쪽에서 페이지를 고르거나 새 페이지를 만드세요.");
    }

    private void setEditorEnabled(boolean enabled) {
        titleField.setEditable(enabled);
        contentArea.setEditable(enabled);
    }

    private void selectInList(int pageId) {
        pageList.clearSelection();
        for (int i = 0; i < listModel.size(); i++) {
            if (listModel.get(i).getPageId() == pageId) {
                pageList.setSelectedIndex(i);
                break;
            }
        }
    }

    private void showInfo(PageDAO.PageInfo page) {
        String who = (page.getUpdatedByName() == null) ? "알 수 없음" : page.getUpdatedByName();
        String when = (page.getUpdatedAt() == null) ? ""
                : new SimpleDateFormat("yyyy-MM-dd HH:mm").format(page.getUpdatedAt());
        infoLabel.setText("마지막 수정: " + who + " · " + when);
    }

    private String templateText(String templateName) {
        String today = LocalDate.now().toString();

        if (templateName.equals("회의록")) {
            return "■ 일시: " + today + "\n"
                    + "■ 참석자: \n\n"
                    + "■ 안건\n1. \n2. \n\n"
                    + "■ 결정 사항\n- \n\n"
                    + "■ 다음 할 일 (담당자 / 마감일)\n[ ] \n[ ] \n";
        }
        if (templateName.equals("발표 준비")) {
            return "■ 발표일: \n■ 발표자: \n\n"
                    + "■ 슬라이드 구성\n1. 소개\n2. 구현 내용\n3. 시연\n4. 계획\n\n"
                    + "■ 준비물 체크\n[ ] 발표 자료\n[ ] 시연 계정 · DB 확인\n[ ] 예상 질문 정리\n";
        }
        if (templateName.equals("할 일 체크리스트")) {
            return "작성일: " + today + "\n\n"
                    + "[ ] \n[ ] \n[ ] \n\n"
                    + "※ 끝낸 일은 [ ]를 [v]로 바꿔 표시하세요.\n";
        }
        return "";
    }
}
