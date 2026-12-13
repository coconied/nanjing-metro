
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;

/**
 * 可视化界面（Swing）。
 * 左边是路网地图，右边是按钮和查询结果。
 *
 * 运行方式：编译后执行  java -cp out Gui
 */
public class Gui extends JPanel implements MouseListener, MouseMotionListener {

    // ==================== 画布与布局数据 ====================

    static final int BASE_W = 1120;
    static final int BASE_H = 840;

    // 每条线的颜色：1号线绿、2号线红、3号线蓝、4号线紫、S1 号线青
    static final Color[] LINE_COLOR = {
        new Color(0x009B3A), new Color(0xE60012), new Color(0x0072BC),
        new Color(0x7B2D8B), new Color(0x00A0E9)
    };

    // 每条线只需给出几个“锚点”：线路号,站名,x,y。
    // 两个锚点之间的站会自动均匀插值，换乘站在两条线上用同一个坐标。
    static final String[] ANCHOR = {
        "0,迈皋桥,320,50",
        "0,南京站,300,170",
        "0,鼓楼,300,330",
        "0,新街口,350,430",
        "0,南京南站,420,680",
        "0,百家湖,560,810",

        "1,鱼嘴,40,540",
        "1,油坊桥,100,520",
        "1,元通,150,495",
        "1,新街口,350,430",
        "1,大行宫,460,410",
        "1,金马路,860,300",
        "1,仙鹤门,930,290",

        "2,林场,620,40",
        "2,泰冯路,580,80",
        "2,南京站,300,170",
        "2,鸡鸣寺,450,320",
        "2,大行宫,460,410",
        "2,南京南站,420,680",

        "3,龙江,170,270",
        "3,鼓楼,300,330",
        "3,鸡鸣寺,450,320",
        "3,金马路,860,300",

        "4,南京南站,420,680",
        "4,禄口机场,760,800"
    };

    static int[] px;          // 每个站的屏幕 x
    static int[] py;          // 每个站的屏幕 y

    // ==================== 界面状态 ====================

    int startId = -1;
    int endId = -1;
    int[] path;                // 当前高亮的路径
    int hoverId = -1;
    boolean faultMode = false;
    int lastType = 0;          // 0=BFS 1=Dijkstra 2=最少换乘 3=含换乘时间

    JTextArea resultArea;
    JLabel statusLabel;
    JToggleButton faultButton;

    // ==================== 布局计算 ====================

    /** 根据锚点算出每个站的坐标 */
    static void buildLayout() {
        px = new int[Metro.n];
        py = new int[Metro.n];

        ArrayList<ArrayList<int[]>> anchors = new ArrayList<>();
        for (int l = 0; l < Metro.L; l++) {
            anchors.add(new ArrayList<>());
        }
        for (String s : ANCHOR) {
            String[] p = s.split(",");
            int l = Integer.parseInt(p[0]);
            int id = Metro.findByName(p[1]);
            anchors.get(l).add(new int[]{id, Integer.parseInt(p[2]), Integer.parseInt(p[3])});
        }

        for (int l = 0; l < Metro.L; l++) {
            ArrayList<Integer> st = Metro.lines.get(l);
            ArrayList<int[]> as = anchors.get(l);
            as.sort((a, b) -> st.indexOf(a[0]) - st.indexOf(b[0]));

            for (int k = 0; k + 1 < as.size(); k++) {
                int[] a = as.get(k);
                int[] b = as.get(k + 1);
                int ia = st.indexOf(a[0]);
                int ib = st.indexOf(b[0]);
                for (int i = ia; i <= ib; i++) {
                    double t = (double) (i - ia) / (ib - ia);
                    int id = st.get(i);
                    px[id] = (int) Math.round(a[1] + t * (b[1] - a[1]));
                    py[id] = (int) Math.round(a[2] + t * (b[2] - a[2]));
                }
            }
        }
    }

    // ==================== 构造与界面 ====================

    public Gui() {
        setPreferredSize(new Dimension(BASE_W, BASE_H));
        setBackground(new Color(0xF7F9FC));
        addMouseListener(this);
        addMouseMotionListener(this);
    }

    JButton button(String text, int type) {
        JButton b = new JButton(text);
        b.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        b.addActionListener(e -> runQuery(type));
        return b;
    }

    JPanel buildSidePanel() {
        JPanel side = new JPanel(new BorderLayout(0, 10));
        side.setPreferredSize(new Dimension(330, BASE_H));
        side.setBackground(Color.WHITE);
        side.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBackground(Color.WHITE);

        JLabel title = new JLabel("查询与操作");
        title.setFont(new Font("Microsoft YaHei", Font.BOLD, 17));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(title);
        top.add(Box.createVerticalStrut(6));

        statusLabel = new JLabel("点击地图上的站点：第 1 次选起点，第 2 次选终点");
        statusLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(0x57606A));
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(statusLabel);
        top.add(Box.createVerticalStrut(10));

        JPanel buttons = new JPanel(new GridLayout(0, 1, 5, 5));
        buttons.setBackground(Color.WHITE);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(310, 320));
        buttons.add(button("① 最少站数（BFS）", 0));
        buttons.add(button("② 最短时间（Dijkstra）", 1));

        faultButton = new JToggleButton("③ 故障模式：关");
        faultButton.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        faultButton.addActionListener(e -> {
            faultMode = faultButton.isSelected();
            faultButton.setText("③ 故障模式：" + (faultMode ? "开（点站关闭/恢复）" : "关"));
            setStatus(faultMode ? "故障模式：点击站点可以关闭或恢复它" : "已退出故障模式");
            repaint();
        });
        buttons.add(faultButton);

        JButton restore = new JButton("④ 恢复全部线路");
        restore.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        restore.addActionListener(e -> {
            Metro.resetFault();
            path = null;
            resultArea.setText("");
            setStatus("已恢复全部线路");
            showComponents();
            repaint();
        });
        buttons.add(restore);

        JButton clear = new JButton("⑤ 清除选择");
        clear.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        clear.addActionListener(e -> {
            startId = -1;
            endId = -1;
            path = null;
            resultArea.setText("");
            setStatus("已清除，请重新点击起点");
            repaint();
        });
        buttons.add(clear);

        top.add(buttons);
        top.add(Box.createVerticalStrut(10));
        top.add(legend());

        resultArea = new JTextArea();
        resultArea.setEditable(false);
        resultArea.setLineWrap(true);
        resultArea.setWrapStyleWord(true);
        resultArea.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        resultArea.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        side.add(top, BorderLayout.NORTH);
        side.add(new JScrollPane(resultArea), BorderLayout.CENTER);
        return side;
    }

    JPanel legend() {
        JPanel p = new JPanel(new GridLayout(0, 1, 0, 2));
        p.setBackground(Color.WHITE);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel t = new JLabel("线路颜色");
        t.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        t.setForeground(new Color(0x57606A));
        p.add(t);
        for (int l = 0; l < Metro.L; l++) {
            JLabel lb = new JLabel("■ " + Metro.LINE_NAME[l]);
            lb.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
            lb.setForeground(LINE_COLOR[l]);
            p.add(lb);
        }
        return p;
    }

    void setStatus(String s) {
        if (statusLabel != null) statusLabel.setText("<html>" + s + "</html>");
    }

    // ==================== 查询 ====================

    void runQuery(int type) {
        lastType = type;
        if (startId < 0 || endId < 0) {
            setStatus("请先在地图上点击起点和终点");
            return;
        }
        int[] visited = new int[1];
        Metro.Result r;
        if (type == 0) {
            r = Metro.bfs(startId, endId, visited);
        } else {
            r = Metro.dijkstra(startId, endId, visited);
        }

        if (r == null) {
            path = null;
            resultArea.setText("两站之间不可达。\n\n可能是中间的站点或区间被人为关闭了，\n可以按“恢复全部线路”再试。");
        } else {
            path = r.path;
            showResult(r, type, visited[0]);
        }
        repaint();
    }

    void showResult(Metro.Result r, int type, int visited) {
        StringBuilder sb = new StringBuilder();
        sb.append("起点：").append(Metro.name.get(startId)).append("\n");
        sb.append("终点：").append(Metro.name.get(endId)).append("\n\n");
        sb.append("经过站数：").append(r.path.length).append(" 站（")
          .append(r.path.length - 1).append(" 个区间）\n");
        int transfers = Metro.countTransfers(r.path);
        sb.append("换乘次数：").append(transfers).append(" 次\n");
        if (transfers > 0) {
            sb.append("换乘站点：").append(Metro.transferText(r.path)).append("\n");
        }
        boolean withTransfer = type >= 2;
        sb.append("预计时间：").append(Metro.pathTime(r.path, withTransfer)).append(" 分钟")
          .append(withTransfer ? "（含换乘）" : "（不含换乘）").append("\n");
        sb.append("搜索访问结点数：").append(visited).append("\n\n");

        sb.append("乘车路线：\n");
        int i = 0;
        while (i + 1 < r.path.length) {
            int l = Metro.lineOf(r.path[i], r.path[i + 1]);
            int j = i;
            while (j + 1 < r.path.length && Metro.lineOf(r.path[j], r.path[j + 1]) == l) {
                j++;
            }
            sb.append("  ").append(Metro.LINE_NAME[l]).append("：")
              .append(Metro.name.get(r.path[i])).append(" → ")
              .append(Metro.name.get(r.path[j])).append("（")
              .append(j - i).append(" 个区间，")
              .append((j - i) * Metro.LINE_TIME[l]).append(" 分钟）\n");
            i = j;
        }
        sb.append("\n完整路径：\n");
        for (int k = 0; k < r.path.length; k++) {
            if (k > 0) sb.append(" → ");
            sb.append(Metro.name.get(r.path[k]));
        }
        resultArea.setText(sb.toString());
        resultArea.setCaretPosition(0);
    }

    void showComponents() {
        int[] comp = new int[Metro.n];
        int c = Metro.countComponents(comp);
        setStatus("当前路网有 " + c + " 个连通分量");
    }

    // ==================== 鼠标 ====================

    int findStation(int mx, int my) {
        int best = -1;
        int bestD = 18 * 18;
        for (int i = 0; i < Metro.n; i++) {
            int dx = mx - px[i];
            int dy = my - py[i];
            int d = dx * dx + dy * dy;
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    public void mouseClicked(MouseEvent e) {
        int id = findStation(e.getX(), e.getY());
        if (id < 0) return;

        if (faultMode) {
            toggleFault(id);
            return;
        }

        if (startId < 0 || (startId >= 0 && endId >= 0)) {
            startId = id;
            endId = -1;
            path = null;
            resultArea.setText("");
            setStatus("起点：" + Metro.name.get(id) + "，请点击终点");
        } else {
            if (id == startId) return;
            endId = id;
            runQuery(lastType);
        }
        repaint();
    }

    void toggleFault(int id) {
        Metro.down[id] = !Metro.down[id];
        Metro.buildGraph();
        if (startId == id || endId == id) {
            startId = -1;
            endId = -1;
            path = null;
            resultArea.setText("");
        } else if (path != null) {
            for (int v : path) {
                if (Metro.down[v]) {
                    path = null;
                    break;
                }
            }
        }
        setStatus((Metro.down[id] ? "已关闭：" : "已恢复：") + Metro.name.get(id));
        if (startId >= 0 && endId >= 0 && path == null) {
            runQuery(lastType);
        }
        repaint();
    }

    public void mouseMoved(MouseEvent e) {
        int id = findStation(e.getX(), e.getY());
        if (id != hoverId) {
            hoverId = id;
            if (id >= 0) {
                setStatus(Metro.name.get(id) + "（" + Metro.lineCountOf(id) + " 条线）");
            }
            repaint();
        }
    }

    public void mousePressed(MouseEvent e) { }
    public void mouseReleased(MouseEvent e) { }
    public void mouseEntered(MouseEvent e) { }
    public void mouseExited(MouseEvent e) { hoverId = -1; repaint(); }
    public void mouseDragged(MouseEvent e) { }

    // ==================== 绘制 ====================

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 标题
        g.setColor(new Color(0x1F2328));
        g.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
        g.drawString("南京地铁路网", 28, 40);
        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        g.setColor(new Color(0x59636E));
        g.drawString("点击站点选择起点 / 终点", 28, 60);

        // 1. 画线路：正常区间画彩色粗线，故障区间画灰色虚线
        for (int l = 0; l < Metro.L; l++) {
            ArrayList<Integer> st = Metro.lines.get(l);
            for (int k = 0; k + 1 < st.size(); k++) {
                int a = st.get(k);
                int b = st.get(k + 1);
                boolean broken = Metro.down[a] || Metro.down[b] || Metro.matrix[a][b] == 0;
                if (broken) {
                    g.setColor(new Color(0xC9CDD3));
                    g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                            1f, new float[]{8f, 6f}, 0f));
                } else {
                    g.setColor(LINE_COLOR[l]);
                    g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                }
                g.drawLine(px[a], py[a], px[b], py[b]);
            }
        }

        // 2. 画高亮路径
        if (path != null) {
            g.setColor(new Color(0xE5484D));
            g.setStroke(new BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int k = 0; k + 1 < path.length; k++) {
                int a = path[k];
                int b = path[k + 1];
                g.drawLine(px[a], py[a], px[b], py[b]);
            }
        }

        // 3. 画站点
        for (int i = 0; i < Metro.n; i++) {
            boolean transfer = Metro.lineCountOf(i) >= 2;
            int r = transfer ? 6 : 4;
            if (Metro.down[i]) {
                g.setColor(new Color(0xE6E8EB));
                g.fillOval(px[i] - 8, py[i] - 8, 16, 16);
                g.setColor(new Color(0xCF222E));
                g.setStroke(new BasicStroke(2.6f));
                g.drawLine(px[i] - 6, py[i] - 6, px[i] + 6, py[i] + 6);
                g.drawLine(px[i] - 6, py[i] + 6, px[i] + 6, py[i] - 6);
            } else {
                g.setColor(Color.WHITE);
                g.fillOval(px[i] - r, py[i] - r, r * 2, r * 2);
                g.setColor(lineColorOf(i));
                g.setStroke(new BasicStroke(transfer ? 2.6f : 1.8f));
                g.drawOval(px[i] - r, py[i] - r, r * 2, r * 2);
            }
        }

        // 4. 起点、终点、鼠标悬停
        if (startId >= 0) {
            g.setColor(new Color(0x1A7F37));
            g.setStroke(new BasicStroke(3f));
            g.drawOval(px[startId] - 11, py[startId] - 11, 22, 22);
        }
        if (endId >= 0) {
            g.setColor(new Color(0x0969DA));
            g.setStroke(new BasicStroke(3f));
            g.drawOval(px[endId] - 11, py[endId] - 11, 22, 22);
        }
        if (hoverId >= 0 && hoverId != startId && hoverId != endId) {
            g.setColor(new Color(0xD4A72C));
            g.setStroke(new BasicStroke(2f));
            g.drawOval(px[hoverId] - 9, py[hoverId] - 9, 18, 18);
        }

        // 5. 站名
        drawLabels(g);
    }

    Color lineColorOf(int id) {
        for (int l = 0; l < Metro.L; l++) {
            if (Metro.pos[id * Metro.L + l] >= 0) {
                return LINE_COLOR[l];
            }
        }
        return Color.GRAY;
    }

    void drawLabels(Graphics2D g) {
        ArrayList<Rectangle> used = new ArrayList<>();
        ArrayList<Integer> order = new ArrayList<>();

        // 先画换乘站和起终点，再画路径上的站，最后画其余站，避免重要的名字被挤掉
        for (int i = 0; i < Metro.n; i++) {
            if (Metro.lineCountOf(i) >= 2) order.add(i);
        }
        if (startId >= 0 && !order.contains(startId)) order.add(startId);
        if (endId >= 0 && !order.contains(endId)) order.add(endId);
        if (path != null) {
            for (int id : path) {
                if (!order.contains(id)) order.add(id);
            }
        }
        for (int i = 0; i < Metro.n; i++) {
            if (!order.contains(i)) order.add(i);
        }

        for (int id : order) {
            boolean important = Metro.lineCountOf(id) >= 2 || id == startId || id == endId;
            String s = Metro.name.get(id);
            Font f = new Font("Microsoft YaHei", important ? Font.BOLD : Font.PLAIN, important ? 12 : 11);
            g.setFont(f);
            FontMetrics fm = g.getFontMetrics();
            int w = fm.stringWidth(s);
            int h = fm.getHeight();

            // 依次尝试：右上、右下、左上、左下、右侧、左侧、更远的右上/右下
            int[][] offsets = {
                {10, -h - 7}, {10, 7}, {-w - 10, -h - 7}, {-w - 10, 7},
                {10, -h / 2}, {-w - 10, -h / 2},
                {10, -h - 18}, {10, h + 10}
            };

            int bx = Integer.MIN_VALUE;
            int by = 0;
            for (int[] o : offsets) {
                int x = px[id] + o[0];
                int y = py[id] + o[1];
                Rectangle r = new Rectangle(x - 3, y - 2, w + 6, h + 4);
                if (!hitAny(used, r) && !hitsLine(r)) {
                    bx = x;
                    by = y;
                    used.add(r);
                    break;
                }
            }
            if (bx == Integer.MIN_VALUE) {
                // 实在放不下就先放右上，宁可稍微挤一点，也不要少一个站名
                bx = px[id] + 10;
                by = py[id] - h - 7;
                used.add(new Rectangle(bx - 3, by - 2, w + 6, h + 4));
            }

            int baseline = by + fm.getAscent();
            // 白色底，避免文字和线路叠在一起看不清
            g.setColor(new Color(255, 255, 255, 238));
            g.fillRoundRect(bx - 3, by - 2, w + 6, h + 3, 6, 6);
            if (id == startId) {
                g.setColor(new Color(0x1A7F37));
            } else if (id == endId) {
                g.setColor(new Color(0x0969DA));
            } else if (Metro.down[id]) {
                g.setColor(new Color(0x8C959F));
            } else {
                g.setColor(new Color(0x24292F));
            }
            g.drawString(s, bx, baseline);
        }
    }

    /** 站名底框有没有压到线路上 */
    boolean hitsLine(Rectangle r) {
        for (int l = 0; l < Metro.L; l++) {
            ArrayList<Integer> st = Metro.lines.get(l);
            for (int k = 0; k + 1 < st.size(); k++) {
                int a = st.get(k);
                int b = st.get(k + 1);
                if (r.intersectsLine(px[a], py[a], px[b], py[b])) {
                    return true;
                }
            }
        }
        return false;
    }

    boolean hitAny(ArrayList<Rectangle> list, Rectangle r) {
        for (Rectangle x : list) {
            if (x.intersects(r)) return true;
        }
        return false;
    }

    // ==================== 程序入口 ====================

    public static void main(String[] args) {
        Metro.initData();
        Metro.resetFault();
        buildLayout();

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // 用默认外观也可以
        }

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("南京地铁路径查询系统 · 可视化");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout());

            Gui map = new Gui();
            frame.add(map, BorderLayout.CENTER);
            frame.add(map.buildSidePanel(), BorderLayout.EAST);

            frame.setResizable(false);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
