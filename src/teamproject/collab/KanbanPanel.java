package teamproject.collab;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import teamproject.task.TaskDAO;

public class KanbanPanel extends JPanel {

    private final Connection conn;
    private final int teamId;

    private final List<DefaultListModel<KanbanDAO.Card>> models = new ArrayList<>();
    private final List<JList<KanbanDAO.Card>> lists = new ArrayList<>();
    private final JLabel[] countLabels = new JLabel[3];

    public KanbanPanel(Connection conn, int teamId) {
        this.conn = conn;
        this.teamId = teamId;

        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel("칸반 보드  ·  업무를 상태별로 한눈에 보고 단계를 옮깁니다");
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 15));
        add(titleLabel, BorderLayout.NORTH);

        JPanel columnsPanel = new JPanel(new GridLayout(1, 3, 10, 10));
        Color[] headerColors = {
                new Color(255, 224, 178),
                new Color(187, 222, 251),
                new Color(200, 230, 201)
        };

        for (int i = 0; i < 3; i++) {
            DefaultListModel<KanbanDAO.Card> model = new DefaultListModel<>();
            JList<KanbanDAO.Card> list = new JList<>(model);
            list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            list.setFont(new Font("맑은 고딕", Font.PLAIN, 13));
            list.setFixedCellHeight(28);
            models.add(model);
            lists.add(list);

            final int columnIndex = i;
            list.addListSelectionListener(new ListSelectionListener() {
                @Override
                public void valueChanged(ListSelectionEvent e) {
                    if (!e.getValueIsAdjusting() && list.getSelectedIndex() != -1) {
                        clearOtherSelections(columnIndex);
                    }
                }
            });

            countLabels[i] = new JLabel(TaskDAO.STATUS_LIST[i], JLabel.CENTER);
            countLabels[i].setOpaque(true);
            countLabels[i].setBackground(headerColors[i]);
            countLabels[i].setFont(new Font("맑은 고딕", Font.BOLD, 14));
            countLabels[i].setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

            JPanel columnPanel = new JPanel(new BorderLayout());
            columnPanel.setBorder(BorderFactory.createLineBorder(headerColors[i].darker()));
            columnPanel.add(countLabels[i], BorderLayout.NORTH);
            columnPanel.add(new JScrollPane(list), BorderLayout.CENTER);
            columnsPanel.add(columnPanel);
        }
        add(columnsPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton prevButton = new JButton("← 이전 단계");
        JButton nextButton = new JButton("다음 단계 →");
        JButton refreshButton = new JButton("새로고침");
        buttonPanel.add(prevButton);
        buttonPanel.add(nextButton);
        buttonPanel.add(refreshButton);
        add(buttonPanel, BorderLayout.SOUTH);

        prevButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                moveSelected(-1);
            }
        });
        nextButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // 흐름 [칸반 4] [다음 단계 →] 버튼 → moveSelected(1)
                moveSelected(1);
            }
        });
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                reload();
            }
        });

        // 흐름 [칸반 1] 화면을 만들면 reload()로 카드를 채움
        reload();
    }

    public void reload() {
        try {
            // 흐름 [칸반 2] DB에서 카드 읽기 → KanbanDAO.loadCards(). 그다음 상태별 칸에 나눠 담음
            List<KanbanDAO.Card> cards = KanbanDAO.loadCards(conn, teamId);

            for (int i = 0; i < 3; i++) {
                models.get(i).clear();
            }

            for (KanbanDAO.Card card : cards) {
                int column = columnOf(card.getStatus());
                models.get(column).addElement(card);
            }

            for (int i = 0; i < 3; i++) {
                countLabels[i].setText(TaskDAO.STATUS_LIST[i] + " (" + models.get(i).size() + ")");
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "업무 불러오기 실패: " + e.getMessage());
        }
    }

    private int columnOf(String status) {
        for (int i = 0; i < TaskDAO.STATUS_LIST.length; i++) {
            if (TaskDAO.STATUS_LIST[i].equals(status)) {
                return i;
            }
        }
        return 0;
    }

    private void moveSelected(int direction) {
        for (int i = 0; i < 3; i++) {
            KanbanDAO.Card card = lists.get(i).getSelectedValue();
            if (card == null) {
                continue;
            }

            int target = i + direction;
            if (target < 0 || target > 2) {
                JOptionPane.showMessageDialog(this, "더 옮길 수 있는 단계가 없습니다.");
                return;
            }

            try {
                // 흐름 [칸반 5] DB의 상태를 바꿈 → TaskDAO.updateTaskStatus(), 그다음 reload()로 다시 그림
                TaskDAO.updateTaskStatus(conn, card.getTaskId(), TaskDAO.STATUS_LIST[target]);
                reload();
                selectCard(target, card.getTaskId());
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(this, "상태 변경 실패: " + e.getMessage());
            }
            return;
        }

        JOptionPane.showMessageDialog(this, "옮길 업무 카드를 먼저 선택하세요.");
    }

    private void clearOtherSelections(int keepColumn) {
        for (int i = 0; i < 3; i++) {
            if (i != keepColumn) {
                lists.get(i).clearSelection();
            }
        }
    }

    private void selectCard(int column, int taskId) {
        DefaultListModel<KanbanDAO.Card> model = models.get(column);
        for (int i = 0; i < model.size(); i++) {
            if (model.get(i).getTaskId() == taskId) {
                lists.get(column).setSelectedIndex(i);
                return;
            }
        }
    }
}
