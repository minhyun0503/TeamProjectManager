package teamproject.collab; // 이 파일이 속한 패키지

import java.awt.BorderLayout; // BorderLayout: 위·아래·좌·우·가운데 배치
import java.awt.FlowLayout; // FlowLayout: 한 줄로 차례대로 배치
import java.awt.Font; // Font: 글꼴
import java.awt.event.ActionEvent; // ActionEvent: 버튼 클릭 이벤트
import java.awt.event.ActionListener; // ActionListener: 버튼 클릭을 감지하는 인터페이스
import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.SQLException; // SQLException: DB 관련 오류
import java.text.SimpleDateFormat; // SimpleDateFormat: 날짜를 글자로 바꾸는 클래스
import java.time.LocalDate; // LocalDate: 날짜(년-월-일)
import java.util.List; // List: 목록 인터페이스

import javax.swing.BorderFactory; // BorderFactory: 테두리·여백 만들기
import javax.swing.DefaultListModel; // DefaultListModel: 목록 데이터
import javax.swing.JButton; // JButton: 버튼
import javax.swing.JLabel; // JLabel: 글자 표시
import javax.swing.JList; // JList: 목록 화면
import javax.swing.JOptionPane; // JOptionPane: 팝업 창
import javax.swing.JPanel; // JPanel: 부품을 담는 판
import javax.swing.JScrollPane; // JScrollPane: 스크롤 영역
import javax.swing.JSplitPane; // JSplitPane: 좌우로 나누는 판
import javax.swing.JTextArea; // JTextArea: 여러 줄 입력칸
import javax.swing.JTextField; // JTextField: 한 줄 입력칸
import javax.swing.ListSelectionModel; // ListSelectionModel: 목록 선택 방식 상수
import javax.swing.event.DocumentEvent; // DocumentEvent: 글자 변경 이벤트
import javax.swing.event.DocumentListener; // DocumentListener: 글자 변경을 감지하는 인터페이스
import javax.swing.event.ListSelectionEvent; // ListSelectionEvent: 목록 선택 이벤트
import javax.swing.event.ListSelectionListener; // ListSelectionListener: 목록 선택을 감지하는 인터페이스
import teamproject.common.LoginUser; // DB·공통 담당 LoginUser 클래스를 쓰려고 가져옴

// 문서 페이지 화면 (노션처럼 왼쪽 페이지 목록 + 오른쪽 편집 영역)
// - 새 페이지를 만들 때 회의록 · 발표 준비 같은 서식(템플릿)을 고를 수 있다.
// - 저장하지 않고 다른 페이지로 넘어가면 저장할지 물어본다.
public class PagePanel extends JPanel { // JPanel을 상속한 문서 화면

    // 새 페이지 서식 이름과 내용 (순서를 맞춰서 사용)
    private static final String[] TEMPLATE_NAMES = {"빈 페이지", "회의록", "발표 준비", "할 일 체크리스트"}; // 새 페이지 서식 이름 4개

    private final Connection conn; // DB 연결
    private final int teamId; // 팀 번호

    private DefaultListModel<PageDAO.PageItem> listModel; // 왼쪽 목록의 데이터
    private JList<PageDAO.PageItem> pageList;             // 왼쪽 목록
    private JTextField titleField;                        // 제목 입력칸
    private JTextArea contentArea;                        // 본문 입력칸
    private JLabel infoLabel;                             // 마지막 수정 안내

    private int currentPageId = 0;   // 지금 열려 있는 페이지 번호 (0이면 없음)
    private boolean changed = false; // 저장하지 않은 수정이 있는지
    private boolean loading = false; // 프로그램이 글을 채우는 중인지
    private boolean selecting = false; // 목록 선택을 코드로 바꾸는 중인지

    public PagePanel(Connection conn, int teamId) { // 문서 화면 생성자
        this.conn = conn; // 받은 DB 연결를 필드에 저장
        this.teamId = teamId; // 받은 팀 번호를 필드에 저장

        setLayout(new BorderLayout(5, 5)); // 바깥 배치 (간격 5)
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10)); // 가장자리 여백 10

        // ── 왼쪽: 페이지 목록 + 버튼 ──
        listModel = new DefaultListModel<>(); // 페이지 목록 데이터
        pageList = new JList<>(listModel); // 목록 화면
        pageList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); // 한 개만 선택
        pageList.setFont(new Font("맑은 고딕", Font.PLAIN, 13)); // 목록 글꼴

        JPanel leftButtons = new JPanel(new FlowLayout(FlowLayout.LEFT)); // 왼쪽 아래 버튼 패널
        JButton newButton = new JButton("+ 새 페이지"); // 새 페이지 버튼
        JButton deleteButton = new JButton("삭제"); // 삭제 버튼
        JButton refreshButton = new JButton("새로고침"); // 새로고침 버튼
        leftButtons.add(newButton); // newButton를 leftButtons에 추가
        leftButtons.add(deleteButton); // deleteButton를 leftButtons에 추가
        leftButtons.add(refreshButton); // refreshButton를 leftButtons에 추가

        JPanel leftPanel = new JPanel(new BorderLayout(5, 5)); // 왼쪽 전체 패널
        leftPanel.add(new JLabel("페이지 목록"), BorderLayout.NORTH); // 위쪽 '페이지 목록' 글자
        leftPanel.add(new JScrollPane(pageList), BorderLayout.CENTER); // 가운데 스크롤 목록
        leftPanel.add(leftButtons, BorderLayout.SOUTH); // leftButtons를 아래쪽에 붙임

        // ── 오른쪽: 제목 · 본문 · 저장 ──
        titleField = new JTextField(); // 제목 입력칸
        titleField.setFont(new Font("맑은 고딕", Font.BOLD, 18)); // 제목 글꼴 (굵게, 18)

        contentArea = new JTextArea(); // 본문 입력칸
        contentArea.setFont(new Font("맑은 고딕", Font.PLAIN, 14)); // 본문 글꼴
        contentArea.setLineWrap(true); // 자동 줄바꿈
        contentArea.setWrapStyleWord(true); // 단어 단위로 줄바꿈

        JButton saveButton = new JButton("저장"); // 저장 버튼
        infoLabel = new JLabel("왼쪽에서 페이지를 고르거나 새 페이지를 만드세요."); // 안내 글자

        JPanel rightBottom = new JPanel(new BorderLayout()); // 오른쪽 아래 패널
        rightBottom.add(infoLabel, BorderLayout.WEST); // infoLabel를 왼쪽에 붙임
        rightBottom.add(saveButton, BorderLayout.EAST); // saveButton를 오른쪽에 붙임

        JPanel rightPanel = new JPanel(new BorderLayout(5, 5)); // 오른쪽 전체 패널
        rightPanel.add(titleField, BorderLayout.NORTH); // titleField를 위쪽에 붙임
        rightPanel.add(new JScrollPane(contentArea), BorderLayout.CENTER); // 가운데 스크롤 본문
        rightPanel.add(rightBottom, BorderLayout.SOUTH); // rightBottom를 아래쪽에 붙임

        // JSplitPane: 왼쪽 · 오른쪽 사이 경계선을 마우스로 옮길 수 있는 패널
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel); // 왼쪽·오른쪽을 나누는 판 (경계선 이동 가능)
        splitPane.setDividerLocation(220); // 경계선 위치 220px
        add(splitPane, BorderLayout.CENTER); // splitPane를 가운데에 붙임

        // ── 이벤트 연결 ──
        // DocumentListener: 입력칸의 글자가 바뀔 때 자동으로 호출되는 메서드 3개를 가진 인터페이스 (익명 클래스로 구현)
        // 객체 하나를 만들어 제목칸과 본문칸에 같이 연결한다
        DocumentListener changeListener = new DocumentListener() { // 글자 변경 리스너 객체 (익명 클래스)
            public void insertUpdate(DocumentEvent e) { markChanged(); } // 글자가 들어오면 수정 표시
            public void removeUpdate(DocumentEvent e) { markChanged(); } // 글자가 지워지면 수정 표시
            public void changedUpdate(DocumentEvent e) { markChanged(); } // 글자 모양이 바뀌면 수정 표시
        };
        titleField.getDocument().addDocumentListener(changeListener); // 제목칸에 리스너 연결
        contentArea.getDocument().addDocumentListener(changeListener); // 본문칸에 리스너 연결

        // 목록에서 다른 페이지를 고르면 그 페이지를 연다
        // (목록 선택이 바뀌면 자바가 valueChanged()를 자동으로 호출한다)
        pageList.addListSelectionListener(new ListSelectionListener() { // 목록 선택 리스너 (익명 클래스)
            @Override
            public void valueChanged(ListSelectionEvent e) { // 선택이 바뀌면 자동 호출
                // getValueIsAdjusting(): 마우스를 누르고 있는 중간 이벤트는 건너뜀
                if (!e.getValueIsAdjusting() && !selecting) { // 선택이 끝났고 코드가 바꾸는 중이 아니면
                    openSelectedPage(); // 고른 페이지 열기
                }
            }
        });

        // 버튼을 누르면 자바가 actionPerformed()를 자동으로 호출한다 (익명 클래스로 ActionListener 구현)
        newButton.addActionListener(new ActionListener() { // 새 페이지 버튼 리스너
            @Override
            public void actionPerformed(ActionEvent e) { // 누르면 자동 호출
                // 흐름 [문서 1] [+ 새 페이지] 버튼 → newPage()
                newPage(); // 새 페이지 만들기
            }
        });
        deleteButton.addActionListener(new ActionListener() { // 삭제 버튼 리스너
            @Override
            public void actionPerformed(ActionEvent e) { // 누르면 자동 호출
                deletePage(); // 페이지 삭제
            }
        });
        refreshButton.addActionListener(new ActionListener() { // 새로고침 버튼 리스너
            @Override
            public void actionPerformed(ActionEvent e) { // 누르면 자동 호출
                reload(); // 목록 다시 읽기 (고치는 중인 글은 그대로 두고, 아니면 본문도 최신으로)
            }
        });
        saveButton.addActionListener(new ActionListener() { // 저장 버튼 리스너
            @Override
            public void actionPerformed(ActionEvent e) { // 누르면 자동 호출
                // 흐름 [문서 4] [저장] 버튼 → savePage() → PageDAO.updatePage()
                savePage(); // 페이지 저장
            }
        });

        setEditorEnabled(false); // 처음에는 편집 잠금
        reload(); // 목록 읽기
    }

    // 페이지 목록 다시 읽기 (탭을 열 때 MainFrame에서도 호출)
    public void reload() { // 페이지 목록을 다시 읽는 메서드
        try { // 오류가 날 수 있는 코드 시작
            List<PageDAO.PageItem> pages = PageDAO.listPages(conn, teamId); // DB에서 목록 읽기

            selecting = true;   // 아래에서 목록을 바꾸는 동안 선택 이벤트 무시
            listModel.clear(); // 목록 비우기
            for (PageDAO.PageItem item : pages) { // 페이지를 하나씩
                listModel.addElement(item); // 목록에 추가
            }
            selectInList(currentPageId); // 보고 있던 페이지를 다시 선택 표시
            selecting = false; // 선택 이벤트 다시 허용

            // [새로고침 수정] 보고 있던 페이지를 내가 고치는 중이 아니면 DB 최신 내용으로 다시 연다.
            // (예전에는 목록만 새로 읽어서, 다른 팀원이 고친 본문이 안 보이고
            //  그대로 저장하면 팀원의 수정이 덮어써졌다)
            if (currentPageId != 0 && !changed) { // 열린 페이지가 있고 고치는 중이 아니면
                refreshOpenPage(); // 본문도 최신으로
            }

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            selecting = false; // 선택 이벤트 다시 허용
            JOptionPane.showMessageDialog(this, "페이지 목록 불러오기 실패: " + e.getMessage()); // 실패 안내
        }
    }

    // 목록에서 고른 페이지 열기
    private void openSelectedPage() { // 목록에서 고른 페이지를 여는 메서드
        PageDAO.PageItem item = pageList.getSelectedValue(); // 고른 페이지
        if (item == null || item.getPageId() == currentPageId) { // 없거나 이미 열린 페이지면
            return; // 끝냄
        }

        // 저장 안 한 내용이 있으면 먼저 물어본다
        if (!askSaveIfChanged()) { // 저장할지 물었는데 취소했으면
            selecting = true; // 선택 이벤트 막기
            selectInList(currentPageId); // 이동 취소: 원래 페이지 선택으로 되돌림
            selecting = false; // 선택 이벤트 허용
            return; // 끝냄
        }

        openPage(item.getPageId()); // 페이지 열기
    }

    // 페이지 번호로 열어서 오른쪽에 보여준다
    // 흐름 [문서 3] PageDAO.findPage()로 읽어 제목·본문을 채움
    private void openPage(int pageId) { // 번호로 페이지를 여는 메서드
        try { // 오류가 날 수 있는 코드 시작
            PageDAO.PageInfo page = PageDAO.findPage(conn, pageId); // DB에서 페이지 읽기
            if (page == null) { // 없으면 (삭제됨)
                JOptionPane.showMessageDialog(this, "다른 팀원이 삭제한 페이지입니다."); // 안내
                currentPageId = 0; // 열린 페이지 없음
                reload(); // 목록 다시 읽기
                return; // 끝냄
            }

            loading = true; // 프로그램이 채우는 중 표시
            titleField.setText(page.getTitle()); // 제목 채우기
            contentArea.setText(page.getContent()); // 본문 채우기
            contentArea.setCaretPosition(0); // 맨 위부터 보이게
            loading = false; // 채우기 끝

            currentPageId = page.getPageId(); // 열린 페이지 번호 저장
            changed = false; // 수정 표시 지우기
            setEditorEnabled(true); // 편집 가능
            showInfo(page); // 마지막 수정 안내

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            loading = false; // 채우기 끝
            JOptionPane.showMessageDialog(this, "페이지 열기 실패: " + e.getMessage()); // 실패 안내
        }
    }

    // 열려 있는 페이지 본문을 DB 최신 내용으로 바꾼다 (커서 위치는 최대한 유지)
    private void refreshOpenPage() throws SQLException { // 열린 페이지를 DB 최신으로 바꾸는 메서드
        PageDAO.PageInfo page = PageDAO.findPage(conn, currentPageId); // DB에서 다시 읽기
        if (page == null) { // 삭제됐으면
            // 다른 팀원이 삭제한 페이지
            clearEditor(); // 편집 영역 비우기
            JOptionPane.showMessageDialog(this, "보고 있던 페이지를 다른 팀원이 삭제했습니다."); // 안내
            return; // 끝냄
        }

        String content = (page.getContent() == null) ? "" : page.getContent(); // 본문 (null이면 빈 글자)
        if (!page.getTitle().equals(titleField.getText()) || !content.equals(contentArea.getText())) { // 제목이나 본문이 다르면
            int caret = contentArea.getCaretPosition(); // 커서 위치 기억
            loading = true; // 채우는 중 표시
            titleField.setText(page.getTitle()); // 제목 바꾸기
            contentArea.setText(content); // 본문 바꾸기
            loading = false; // 채우기 끝
            contentArea.setCaretPosition(Math.min(caret, content.length())); // 커서 되돌리기
        }
        showInfo(page); // 마지막 수정 안내
    }

    // [+ 새 페이지] 버튼: 서식을 고르고 페이지를 만든다
    private void newPage() { // 새 페이지 메서드
        if (!askSaveIfChanged()) { // 저장할지 물었는데 취소했으면
            return; // 끝냄
        }

        String choice = (String) JOptionPane.showInputDialog(this, "어떤 서식으로 만들까요?", "새 페이지", // 서식 고르는 창 (고른 글자 반환)
                JOptionPane.PLAIN_MESSAGE, null, TEMPLATE_NAMES, TEMPLATE_NAMES[0]); // 아이콘 없음, 서식 목록, 기본은 첫 번째
        if (choice == null) { // 취소했으면
            return; // 취소
        }

        String title = choice.equals("빈 페이지") ? "제목 없음" : choice + " (" + LocalDate.now() + ")"; // 제목: 빈 페이지면 '제목 없음', 아니면 서식 이름 + 오늘 날짜

        try { // 오류가 날 수 있는 코드 시작
            // 흐름 [문서 2] DB에 INSERT하고 새 번호를 돌려받음 → PageDAO.insertPage(), 그다음 openPage()
            int newId = PageDAO.insertPage(conn, teamId, title, templateText(choice), LoginUser.getUserId()); // DB에 새 페이지 저장, 새 번호 받기
            currentPageId = newId; // 열린 페이지 번호
            reload(); // 목록 다시 읽기
            openPage(newId); // 새 페이지 열기
            titleField.requestFocus(); // 바로 제목을 고칠 수 있게
            titleField.selectAll(); // 제목칸 글자 전체 선택
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "페이지 만들기 실패: " + e.getMessage()); // 실패 안내
        }
    }

    // [저장] 버튼
    private void savePage() { // 페이지 저장 메서드
        if (currentPageId == 0) { // 열린 페이지가 없으면
            return; // 끝냄
        }

        String title = titleField.getText().trim(); // 제목
        if (title.isEmpty()) { // 비었으면
            JOptionPane.showMessageDialog(this, "제목을 입력하세요."); // 안내
            return; // 끝냄
        }
        if (title.length() > 100) { // 100자를 넘으면
            JOptionPane.showMessageDialog(this, "제목은 100자 이내로 입력하세요."); // 안내
            return; // 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작
            boolean updated = PageDAO.updatePage(conn, currentPageId, title, contentArea.getText(), LoginUser.getUserId()); // DB에 저장 (수정자는 로그인한 사람), 성공 여부 받기
            if (!updated) { // 고친 줄이 없으면(이미 삭제된 페이지)
                JOptionPane.showMessageDialog(this, "다른 팀원이 삭제한 페이지라 저장하지 못했습니다"); // 저장 실패 안내
                return; // 쓴 글과 수정 표시는 그대로 두고 끝냄
            }
            changed = false; // 수정 표시 지우기
            reload(); // 제목이 바뀌었을 수 있으니 목록도 새로
            PageDAO.PageInfo page = PageDAO.findPage(conn, currentPageId); // 다시 읽기
            if (page != null) { // 있으면
                showInfo(page); // 마지막 수정 안내
            }
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "저장 실패: " + e.getMessage()); // 실패 안내
        }
    }

    // [삭제] 버튼
    private void deletePage() { // 페이지 삭제 메서드
        if (currentPageId == 0) { // 열린 페이지가 없으면
            JOptionPane.showMessageDialog(this, "삭제할 페이지를 먼저 고르세요."); // 안내
            return; // 끝냄
        }

        int answer = JOptionPane.showConfirmDialog(this, // 정말 삭제할지 묻기
                "\"" + titleField.getText() + "\" 페이지를 삭제할까요?\n삭제하면 되돌릴 수 없습니다.", // 안내 글자
                "삭제 확인", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE); // 예/아니오, 경고 아이콘
        if (answer != JOptionPane.YES_OPTION) { // 예가 아니면
            return; // 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작
            PageDAO.deletePage(conn, currentPageId); // DB에서 삭제
            clearEditor(); // 편집 영역 비우기
            reload(); // 목록 다시 읽기
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "삭제 실패: " + e.getMessage()); // 실패 안내
        }
    }

    // 저장 안 한 수정이 있으면 저장할지 묻는다. 계속 진행해도 되면 true
    private boolean askSaveIfChanged() { // 저장 안 한 수정이 있으면 묻는 메서드 (계속해도 되면 true)
        if (!changed || currentPageId == 0) { // 수정이 없으면
            return true; // 바로 진행
        }

        int answer = JOptionPane.showConfirmDialog(this, // 저장할지 묻기
                "저장하지 않은 내용이 있습니다. 저장할까요?", "저장 확인", // 안내 글자와 제목
                JOptionPane.YES_NO_CANCEL_OPTION); // 예/아니오/취소

        if (answer == JOptionPane.YES_OPTION) { // 예면
            savePage(); // 저장
            return !changed; // 저장에 성공했을 때만 진행
        }
        if (answer == JOptionPane.NO_OPTION) { // 아니오면
            changed = false; // 버리고 진행
            return true; // 버리고 진행
        }
        return false; // 취소
    }

    // 사용자가 제목 · 본문을 고쳤을 때
    private void markChanged() { // 사용자가 글을 고쳤을 때 메서드
        if (loading || currentPageId == 0) { // 채우는 중이거나 열린 페이지가 없으면
            return; // 무시
        }
        changed = true; // 수정 표시
        infoLabel.setText("수정 중... (저장 버튼을 눌러 주세요)"); // 안내 글자
    }

    // 오른쪽 편집 영역 비우기
    private void clearEditor() { // 편집 영역 비우기 메서드
        loading = true; // 채우는 중 표시
        titleField.setText(""); // 제목 비우기
        contentArea.setText(""); // 본문 비우기
        loading = false; // 채우기 끝

        currentPageId = 0; // 열린 페이지 없음
        changed = false; // 수정 표시 지우기
        setEditorEnabled(false); // 편집 잠금
        infoLabel.setText("왼쪽에서 페이지를 고르거나 새 페이지를 만드세요."); // 안내 글자
    }

    // 페이지가 열려 있을 때만 입력할 수 있게
    private void setEditorEnabled(boolean enabled) { // 편집 가능/잠금 메서드
        titleField.setEditable(enabled); // 제목칸
        contentArea.setEditable(enabled); // 본문칸
    }

    // 목록에서 해당 번호의 페이지를 선택 표시
    private void selectInList(int pageId) { // 목록에서 페이지를 선택 표시하는 메서드
        pageList.clearSelection(); // 선택 지우기
        for (int i = 0; i < listModel.size(); i++) { // 목록을 하나씩 보며
            if (listModel.get(i).getPageId() == pageId) { // 번호가 같으면
                pageList.setSelectedIndex(i); // 선택
                break; // 반복 끝냄
            }
        }
    }

    // "마지막 수정: 이름 · 시각" 안내
    private void showInfo(PageDAO.PageInfo page) { // 마지막 수정 안내 메서드
        String who = (page.getUpdatedByName() == null) ? "알 수 없음" : page.getUpdatedByName(); // 수정자 (없으면 '알 수 없음')
        String when = (page.getUpdatedAt() == null) ? "" // 수정 시각 (없으면 빈 글자)
                : new SimpleDateFormat("yyyy-MM-dd HH:mm").format(page.getUpdatedAt()); // 연-월-일 시:분 모양
        infoLabel.setText("마지막 수정: " + who + " · " + when); // 안내 글자 표시
    }

    // 서식 이름에 맞는 기본 본문
    private String templateText(String templateName) { // 서식별 기본 본문 메서드
        String today = LocalDate.now().toString(); // 오늘 날짜 글자

        if (templateName.equals("회의록")) { // 회의록이면
            return "■ 일시: " + today + "\n" // 회의록 본문
                    + "■ 참석자: \n\n" // 참석자
                    + "■ 안건\n1. \n2. \n\n" // 안건
                    + "■ 결정 사항\n- \n\n" // 결정 사항
                    + "■ 다음 할 일 (담당자 / 마감일)\n[ ] \n[ ] \n"; // 다음 할 일
        }
        if (templateName.equals("발표 준비")) { // 발표 준비면
            return "■ 발표일: \n■ 발표자: \n\n" // 발표 준비 본문
                    + "■ 슬라이드 구성\n1. 소개\n2. 구현 내용\n3. 시연\n4. 계획\n\n" // 슬라이드 구성
                    + "■ 준비물 체크\n[ ] 발표 자료\n[ ] 시연 계정 · DB 확인\n[ ] 예상 질문 정리\n"; // 준비물 체크
        }
        if (templateName.equals("할 일 체크리스트")) { // 체크리스트면
            return "작성일: " + today + "\n\n" // 체크리스트 본문
                    + "[ ] \n[ ] \n[ ] \n\n" // 빈 체크 칸 3개
                    + "※ 끝낸 일은 [ ]를 [v]로 바꿔 표시하세요.\n"; // 표시 방법 안내
        }
        return ""; // 빈 페이지
    }
}
