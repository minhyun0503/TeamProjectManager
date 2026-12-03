package teamproject.material; // 이 파일이 속한 패키지

import java.awt.BorderLayout; // BorderLayout: 위·아래·좌·우·가운데 배치
import java.awt.Desktop; // Desktop: 기본 프로그램(브라우저) 열기
import java.awt.FlowLayout; // FlowLayout: 한 줄로 차례대로 배치
import java.awt.GridBagConstraints; // GridBagConstraints: GridBagLayout 칸 설정
import java.awt.GridBagLayout; // GridBagLayout: 칸마다 위치를 정하는 배치
import java.awt.Insets; // Insets: 안쪽 여백 값
import java.net.URI; // URI: 인터넷 주소 객체
import java.sql.Connection; // Connection: DB 연결 객체
import java.sql.SQLException; // SQLException: DB 관련 오류
import javax.swing.JButton; // JButton: 버튼
import javax.swing.JLabel; // JLabel: 글자 표시
import javax.swing.JOptionPane; // JOptionPane: 팝업 창
import javax.swing.JPanel; // JPanel: 부품을 담는 판
import javax.swing.JScrollPane; // JScrollPane: 스크롤 영역
import javax.swing.JTable; // JTable: 표 화면
import javax.swing.JTextArea; // JTextArea: 여러 줄 입력칸
import javax.swing.JTextField; // JTextField: 한 줄 입력칸
import javax.swing.table.DefaultTableModel; // DefaultTableModel: 표 데이터

public class MaterialPanel extends JPanel { // JPanel을 상속한 자료 관리 화면

    private Connection conn; // DB 연결
    private int teamId; // 팀 번호
    private JTable materialTable; // 자료 표 화면
    private DefaultTableModel tableModel; // 자료 표 데이터

    public MaterialPanel(Connection conn, int teamId) { // 자료 관리 화면 생성자
        this.conn = conn; // 받은 DB 연결를 필드에 저장
        this.teamId = teamId; // 받은 팀 번호를 필드에 저장

        setLayout(new BorderLayout(5, 5)); // 바깥 배치 (간격 5)

        String[] columns = {"번호", "자료명", "설명", "URL 링크", "등록일"}; // 표의 열 이름 5개
        tableModel = new DefaultTableModel(columns, 0) { // 표 데이터 (익명 클래스로 수정 막기)
            @Override
            public boolean isCellEditable(int row, int column) { // 칸을 고칠 수 있는지 묻는 메서드 재정의
                return false; // 항상 수정 불가
            }
        };

        materialTable = new JTable(tableModel); // 표 화면 생성
        JScrollPane scrollPane = new JScrollPane(materialTable); // 표를 스크롤 영역에 넣음
        add(scrollPane, BorderLayout.CENTER); // scrollPane를 가운데에 붙임

        JButton addButton = new JButton("자료 등록"); // 자료 등록 버튼
        JButton updateButton = new JButton("자료 수정"); // 자료 수정 버튼
        JButton deleteButton = new JButton("자료 삭제"); // 자료 삭제 버튼
        JButton openUrlButton = new JButton("링크 열기"); // 링크 열기 버튼

        // e -> registerMaterial() 는 람다식: "이벤트 e가 오면 registerMaterial()을 실행"하는 ActionListener를 짧게 쓴 문법
        // (new ActionListener() { public void actionPerformed(ActionEvent e) { registerMaterial(); } } 와 같은 뜻)
        // 흐름 [자료 1] [자료 등록] 버튼 → registerMaterial()
        addButton.addActionListener(e -> registerMaterial()); // 누르면 registerMaterial() (람다식)
        updateButton.addActionListener(e -> updateMaterial()); // 누르면 updateMaterial() (람다식)
        deleteButton.addActionListener(e -> deleteMaterial()); // 누르면 deleteMaterial() (람다식)
        openUrlButton.addActionListener(e -> openSelectedUrl()); // 누르면 openSelectedUrl() (람다식)

        JPanel buttonPanel = new JPanel(new FlowLayout()); // 버튼 패널
        buttonPanel.add(addButton); // addButton를 buttonPanel에 추가
        buttonPanel.add(updateButton); // updateButton를 buttonPanel에 추가
        buttonPanel.add(deleteButton); // deleteButton를 buttonPanel에 추가
        buttonPanel.add(openUrlButton); // openUrlButton를 buttonPanel에 추가

        add(buttonPanel, BorderLayout.SOUTH); // buttonPanel를 아래쪽에 붙임

        materialTable.addMouseListener(new java.awt.event.MouseAdapter() { // 표 마우스 리스너 (MouseAdapter 상속 익명 클래스)
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) { // 클릭하면 자동 호출
                if (e.getClickCount() == 2) { // 두 번 클릭이면
                    openSelectedUrl(); // 링크 열기
                }
            }
        });

        reload(); // 처음 표 채우기
    }

    public void reload() { // 표를 다시 채우는 메서드
        try { // 오류가 날 수 있는 코드 시작
            // 흐름 [자료 3] 표 채우기 → MaterialDAO.loadMaterials()
            MaterialDAO.loadMaterials(conn, tableModel, teamId); // DB에서 자료 목록 읽어 표 채우기
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "자료 목록 조회 실패: " + e.getMessage()); // 실패 안내
        }
    }

    private int getSelectedMaterialId() { // 선택한 자료 번호를 돌려주는 메서드
        int row = materialTable.getSelectedRow(); // 선택한 줄 번호
        if (row == -1) return -1; // 선택이 없으면 -1
        return Integer.parseInt(tableModel.getValueAt(row, 0).toString()); // 0번 칸(번호)을 정수로 반환
    }

    private void registerMaterial() { // 자료 등록 메서드
        MaterialDAO.MaterialInfo input = showMaterialDialog("자료 등록", null); // 빈 입력창 띄우기
        if (input == null) return; // 취소했으면 끝냄

        try { // 오류가 날 수 있는 코드 시작
            // 흐름 [자료 2] 입력창(showMaterialDialog) 다음 DB INSERT → MaterialDAO.insertMaterial(), 그다음 reload()
            MaterialDAO.insertMaterial(conn, teamId, input.getTitle(), input.getDescription(), input.getUrl()); // DB에 자료 저장
            JOptionPane.showMessageDialog(this, "자료가 등록되었습니다."); // 성공 안내
            reload(); // 표 다시 채우기
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "자료 등록 실패: " + e.getMessage()); // 실패 안내
        }
    }

    private void updateMaterial() { // 자료 수정 메서드
        int materialId = getSelectedMaterialId(); // 선택한 자료 번호
        if (materialId == -1) { // 선택이 없으면
            JOptionPane.showMessageDialog(this, "수정할 자료를 선택하세요."); // 안내
            return; // 끝냄
        }

        try { // 오류가 날 수 있는 코드 시작
            MaterialDAO.MaterialInfo old = MaterialDAO.findMaterial(conn, materialId); // DB에서 기존 내용 읽기
            if (old == null) { // 없으면
                JOptionPane.showMessageDialog(this, "존재하지 않는 자료입니다."); // 안내
                reload(); // 표 다시 채우기
                return; // 끝냄
            }

            MaterialDAO.MaterialInfo input = showMaterialDialog("자료 수정", old); // 기존 내용이 채워진 입력창
            if (input == null) return; // 취소했으면 끝냄

            boolean updated = MaterialDAO.updateMaterial(conn, materialId, input.getTitle(), input.getDescription(), input.getUrl()); // DB에 수정 저장 (바뀌면 true)
            if (updated) { // 수정됐으면
                JOptionPane.showMessageDialog(this, "자료가 수정되었습니다."); // 성공 안내
            } else {
                JOptionPane.showMessageDialog(this, "수정 실패"); // 실패 안내
            }
            reload(); // 표 다시 채우기

        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "자료 수정 실패: " + e.getMessage()); // 오류 안내
        }
    }

    private void deleteMaterial() { // 자료 삭제 메서드
        int materialId = getSelectedMaterialId(); // 선택한 자료 번호
        if (materialId == -1) { // 선택이 없으면
            JOptionPane.showMessageDialog(this, "삭제할 자료를 선택하세요."); // 안내
            return; // 끝냄
        }

        int confirm = JOptionPane.showConfirmDialog(this, "선택한 자료를 삭제하시겠습니까?", "자료 삭제", JOptionPane.YES_NO_OPTION); // 정말 삭제할지 묻기 (예/아니오)
        if (confirm != JOptionPane.YES_OPTION) return; // 예가 아니면 끝냄

        try { // 오류가 날 수 있는 코드 시작
            MaterialDAO.deleteMaterial(conn, materialId); // DB에서 삭제
            JOptionPane.showMessageDialog(this, "자료가 삭제되었습니다."); // 삭제 안내
            reload(); // 표 다시 채우기
        } catch (SQLException e) { // DB 오류가 나면 여기로 옴
            JOptionPane.showMessageDialog(this, "자료 삭제 실패: " + e.getMessage()); // 실패 안내
        }
    }

    private void openSelectedUrl() { // 선택한 자료의 링크를 여는 메서드
        int row = materialTable.getSelectedRow(); // 선택한 줄 번호
        if (row == -1) { // 선택이 없으면
            JOptionPane.showMessageDialog(this, "열고자 하는 링크의 자료를 선택하세요."); // 안내
            return; // 끝냄
        }

        String url = tableModel.getValueAt(row, 3).toString(); // 3번 칸: URL
        if (url == null || url.trim().isEmpty()) { // 비었으면
            JOptionPane.showMessageDialog(this, "유효한 URL이 없습니다."); // 안내
            return; // 끝냄
        }

        if (!url.startsWith("http://") && !url.startsWith("https://")) { // http로 시작하지 않으면
            url = "https://" + url; // 앞에 https:// 붙이기
        }

        // Desktop(java.awt): 컴퓨터의 기본 프로그램(웹 브라우저 등)을 여는 클래스, URI(java.net): 인터넷 주소를 나타내는 클래스
        try { // 오류가 날 수 있는 코드 시작
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) { // 이 컴퓨터가 브라우저를 열 수 있으면
                // 흐름 [자료 4] 더블클릭·링크 열기 → 기본 브라우저로 URL을 엶
                Desktop.getDesktop().browse(new URI(url)); // 기본 브라우저로 열기
            } else {
                JOptionPane.showMessageDialog(this, "웹 브라우저를 직접 실행할 수 없는 환경입니다.\n주소: " + url); // 못 열면 주소만 안내
            }
        } catch (Exception e) { // 모든 종류의 오류를 여기서 처리
            JOptionPane.showMessageDialog(this, "링크 열기 실패: " + e.getMessage()); // 실패 안내
        }
    }

    private MaterialDAO.MaterialInfo showMaterialDialog(String title, MaterialDAO.MaterialInfo old) { // 자료 입력창 메서드 (취소하면 null)
        JTextField titleField = new JTextField(20); // 자료명 입력칸
        JTextArea descArea = new JTextArea(3, 20); // 설명 입력칸 (3줄)
        JTextField urlField = new JTextField(20); // URL 입력칸

        if (old != null) { // 수정이면 기존 값 채우기
            titleField.setText(old.getTitle()); // 자료명
            descArea.setText(old.getDescription() == null ? "" : old.getDescription()); // 설명 (null이면 빈 글자)
            urlField.setText(old.getUrl()); // URL
        }

        JPanel panel = new JPanel(new GridBagLayout()); // 입력칸 패널 (GridBagLayout)
        GridBagConstraints g = new GridBagConstraints(); // 칸 설정 객체
        g.insets = new Insets(4, 4, 4, 4); // 칸 바깥 여백 4
        g.fill = GridBagConstraints.HORIZONTAL; // 가로로 꽉 채움

        g.gridy = 0; g.gridx = 0; panel.add(new JLabel("자료명 *"), g); // 1줄 왼쪽: 자료명 글자
        g.gridx = 1; panel.add(titleField, g); // 1줄 오른쪽: 입력칸

        g.gridy = 1; g.gridx = 0; panel.add(new JLabel("설명"), g); // 2줄 왼쪽: 설명 글자
        g.gridx = 1; panel.add(new JScrollPane(descArea), g); // 2줄 오른쪽: 설명 칸

        g.gridy = 2; g.gridx = 0; panel.add(new JLabel("URL/링크 *"), g); // 3줄 왼쪽: URL 글자
        g.gridx = 1; panel.add(urlField, g); // 3줄 오른쪽: 입력칸

        while (true) { // 올바르게 입력할 때까지 반복
            int result = JOptionPane.showConfirmDialog(this, panel, title, JOptionPane.OK_CANCEL_OPTION); // 입력창 띄우기
            if (result != JOptionPane.OK_OPTION) return null; // 확인이 아니면 null 반환

            String inputTitle = titleField.getText().trim(); // 자료명
            String inputDesc = descArea.getText().trim(); // 설명
            String inputUrl = urlField.getText().trim(); // URL

            if (inputTitle.isEmpty()) { // 자료명이 비었으면
                JOptionPane.showMessageDialog(this, "자료명을 입력하세요."); // 안내
                continue; // 입력창 다시
            }
            if (inputUrl.isEmpty()) { // URL이 비었으면
                JOptionPane.showMessageDialog(this, "URL 링크를 입력하세요."); // 안내
                continue; // 입력창 다시
            }

            return new MaterialDAO.MaterialInfo(old == null ? 0 : old.getMaterialId(), inputTitle, inputDesc, inputUrl, null); // 입력값으로 MaterialInfo를 만들어 반환
        }
    }
}