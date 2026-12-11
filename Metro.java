import java.util.*;

public class Metro {
    static final String[] LINE_NAME = {"1号线", "2号线", "3号线",  "4号线", "S1号线"};//线路名称
    //各线路站点名称
    static final String[][] STATION_NAME = {
          {"迈皋桥", "红山动物园", "南京站", "新模范马路", "玄武门", "鼓楼", "珠江路", "新街口",
         "张府园", "三山街", "中华门", "安德门", "天隆寺", "软件大道", "花神庙", "南京南站",
         "双龙大道", "河定桥", "胜太路", "百家湖"},

        {"鱼嘴", "油坊桥", "雨润大街", "元通", "奥体东", "兴隆大街", "集庆门大街", "云锦路",
         "莫愁湖", "汉中门", "上海路", "新街口", "大行宫", "西安门", "明故宫", "苜蓿园",
         "下马坊", "孝陵卫", "钟灵街", "马群", "金马路", "仙鹤门"},

        {"林场", "星火路", "泰冯路", "天润城", "柳洲东路", "上元门", "五塘广场", "小市",
         "南京站", "南京林业大学·新庄", "鸡鸣寺", "浮桥", "大行宫", "常府街", "夫子庙",
         "武定门", "雨花门", "卡子门", "大明路", "明发广场", "南京南站"},

        {"龙江", "草场门", "云南路", "鼓楼", "鸡鸣寺", "九华山", "岗子村", "蒋王庙",
         "王家湾", "聚宝山", "苏宁总部·徐庄", "金马路"},

        {"南京南站", "翠屏山", "佛城西路", "吉印大道", "正方中路", "翔宇路北", "翔宇路南", "禄口机场"}
    };
    //各线路运行时间
    static final int[] LINE_TIME ={2,2,2,3,4};
    static int TRANSFER_TIME = 5; //换乘时间
    static final int INF = Integer.MAX_VALUE; //无穷大,表示不可达
    static final int BIG =1000; //大数，设置一次换乘所需要的代价
    static int n =0; //总站点数
    static int L =0; //线路条数
    static ArrayList<String> name = new ArrayList<>(); //编号->站名
    static ArrayList<ArrayList<Integer>> lines = new ArrayList<>(); //每条线的站点编号
    static int[][]matrix; //邻接矩阵
    static ArrayList<ArrayList<int[]>> adj = new ArrayList<>(); //邻接表
    static boolean[] down;//down[i]=true表示站点i故障
    static int downA = -1, downB = -1; //区间故障两端站点编号
    static int[] pos; //pos[i]表示站点i所在的线路编号


    //根据站名查询编号，如果找不到就新增一个编号，如果这个站名出现在多条线路中，那么这个站就是换乘站
    static int id0f(String stationName){
        int id = name.indexOf(stationName);
        if(id>=0){
            return id;
        }
        name.add(stationName);
        return name.size()-1;
    }
    static void initData(){
        L = LINE_NAME.length;
        for (int l=0;l<L;l++){
            ArrayList<Integer> list = new ArrayList<>();
            for(String s: STATION_NAME[l]){
                list.add(id0f(s));
            }
            lines.add(list);
        }
        n = name.size();
    }

    static void buildGraph(){
        matrix =new int[n][n];
        adj =new ArrayList<>();
        for(int i=0;i<n;i++){
            adj.add(new ArrayList<>());
        }
        for (int l=0;l<L;l++){
            ArrayList<Integer> st = lines.get(l);
            for(int k =0;k+1<st.size();k++){
                int a = st.get(k), b = st.get(k+1);
                if(down[a]||down[b]) continue; //站点故障
                if((a==downA&&b==downB)||(a==downB&&b==downA)) continue; //区间故障
                int w = LINE_TIME[l];
                matrix[a][b] = w;
                matrix[b][a] = w;
                adj.get(a).add(new int[]{b,w,l});
                adj.get(b).add(new int[]{a,w,l});
            }
        }
        pos =new int[n*L];
        Arrays.fill(pos,-1);
        for(int l=0;l<L;l++){
            ArrayList<Integer> st = lines.get(l);
            for(int k =0;k<st.size();k++){
                pos[st.get(k)*L+l]=k;
            }
        }
    }


    static int lineOf(int a, int b) {
        for (int l = 0; l < L; l++) {
            ArrayList<Integer> st = lines.get(l);
            for (int k = 0; k + 1 < st.size(); k++) {
                if ((st.get(k) == a && st.get(k + 1) == b) || (st.get(k) == b && st.get(k + 1) == a)) {
                    return l;
                }
            }
        }
        return -1;
    }

    static int lineCountOf(int id) {
        int c = 0;
        for (int l = 0; l < L; l++) {
            if (pos[id * L + l] >= 0) c++;
        }
        return c;
    }

    static int findByName(String stationName) {
        return name.indexOf(stationName);
    }

    
static int countComponents(int[] comp) {
        Arrays.fill(comp, -1);
        int count = 0;
        for (int i = 0; i < n; i++) {
            if (down[i] || comp[i] != -1) continue;
            // 从 i 出发做一次 BFS，能走到的点都属于同一块
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            queue.addLast(i);
            comp[i] = count;
            while (!queue.isEmpty()) {
                int u = queue.pollFirst();
                for (int[] e : adj.get(u)) {
                    int v = e[0];
                    if (comp[v] == -1) {
                        comp[v] = count;
                        queue.addLast(v);
                    }
                }
            }
            count++;
        }
        return count;
    }

    static void showComponents() {
        int[] comp = new int[n];
        int count = countComponents(comp);
        System.out.println("连通分量数量：" + count);

        for (int k = 0; k < count; k++) {
            int size = 0;
            StringBuilder sample = new StringBuilder();
            for (int i = 0; i < n; i++) {
                if (comp[i] == k) {
                    size++;
                    if (size <= 6) sample.append(name.get(i)).append(" ");
                }
            }
            System.out.println("  第 " + (k + 1) + " 块：" + size + " 站（" + sample + "…）");
        }

        boolean hasDown = false;
        for (int i = 0; i < n; i++) {
            if (down[i]) hasDown = true;
        }
        if (hasDown) {
            System.out.print("  故障停运站点：");
            for (int i = 0; i < n; i++) {
                if (down[i]) System.out.print(name.get(i) + " ");
            }
            System.out.println();
        }
    }

    static void resetFault() {
        down = new boolean[n];
        downA = -1;
        downB = -1;
        buildGraph();
    }

static void showNetwork(){
    System.out.println();
    System.out.println("路网共有 " + n + " 个站点，" + L + " 条线路、"+ countTransferStations()+"个换乘站");
    for(int l=0;l<L;l++){
        ArrayList<Integer> st = lines.get(l);
        System.out.println();
        System.out.println("["+LINE_NAME[l]+"]共"+ st.size()+" 站，相邻两站约"+ LINE_TIME[l]+" 分钟");
        for(int k=0;k<st.size();k++){
            System.out.print(String.format("%3d",st.get(k))+pad(name.get(st.get(k)),22));
            if(k%4==3) System.out.println();
        }
        if(st.size()%4!=0) System.out.println();
    }
    System.out.println();
    System.out.print("换乘站：");
    for (int i = 0; i < n; i++) {
        if (lineCountOf(i) >= 2) {
            System.out.print(name.get(i)+"("+ lineCountOf(i) + "条线路) ");
        }
    }
    System.out.println();
}
static int countTransferStations() {
        int c = 0;
        for (int i = 0; i < n; i++) {
            if (lineCountOf(i) >= 2) c++;
        }
        return c;
    }
    static String pad(String s, int width) {
        int len =0;
        for(int i=0;i<s.length();i++){
            len +=(s.charAt(i)<128?1:2);
        }
        StringBuilder sb = new StringBuilder(s);
        while(len<width){
            sb.append(" ");
            len++;
        }
        return sb.toString();
    }

    static int readInt(Scanner sc) {
        while (true) {
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (Exception e) {
                System.out.print("请输入数字：");
            }
        }
    }

     /**
     * 让用户输入站点编号。
     * 输入 -2 显示站点表，输入 -1 取消。
     */
    static int readStation(Scanner sc, String label) {
        while (true) {
            System.out.print("请输入" + label + "编号（-2=查看站点表，-1=取消）：");
            int id = readInt(sc);
            if (id == -1) return -1;
            if (id == -2) {
                showNetwork();
                continue;
            }
            if (id < 0 || id >= n) {
                System.out.println("编号超出范围（0 ~ " + (n - 1) + "）");
                continue;
            }
            if (down[id]) {
                System.out.println("该站当前故障停运，请换一个。");
                continue;
            }
            return id;
        }
    }


    /**
     * 用邻接表做广度优先搜索，求经过站数最少的路径。
     * visited[0] 会记录搜索过程中访问了多少个结点。
     */
    static Result bfs(int s, int t, int[] visited) {
        int[] prev = new int[n];          // prev[v] = 在路径上 v 的前一个站
        Arrays.fill(prev, -1);
        boolean[] seen = new boolean[n];
        ArrayDeque<Integer> queue = new ArrayDeque<>();

        queue.addLast(s);
        seen[s] = true;
        int count = 0;

        while (!queue.isEmpty()) {
            int u = queue.pollFirst();
            count++;
            if (u == t) break;

            for (int[] e : adj.get(u)) {
                int v = e[0];
                if (!seen[v]) {
                    seen[v] = true;
                    prev[v] = u;
                    queue.addLast(v);
                }
            }
        }
        visited[0] = count;

        if (!seen[t]) return null;
        return makeResult(prev, s, t, 0);
    }

    static void queryBFS(Scanner sc) {
        int s = readStation(sc, "起点");
        if(s<0) return;
        int t = readStation(sc, "终点");
        if(t<0) return;
        if(s==t){
            System.out.println("起点和终点相同，请重新选择。");
            return;
        }
        int[] visited = new int[1];
        Result r = bfs(s, t, visited);
        if(r==null){
            System.out.println("起点和终点不连通，请检查是否有站点故障或区间故障。");
            return;
        }
        System.out.println();
        System.out.println("经过站数最少的路径查询结果：");
        printResult(s, t, r.path, false);
        System.out.println("搜索过程中访问了 " + visited[0] + " 个站点。");
    }

    static void queryBFSMatrix(Scanner sc) {
        int s = readStation(sc, "起点");
        if (s < 0) return;
        int t = readStation(sc, "终点");
        if (t < 0) return;
        if (s == t) {
            System.out.println("起点和终点相同。");
            return;
        }
        int[] visited = new int[1];
        Result r = bfsMatrix(s, t, visited);
        if (r == null) {
            System.out.println("两站之间不可达（可能有故障）。");
            return;
        }
        System.out.println();
        System.out.println("【最少站数路径 · 邻接矩阵】");
        printResult(s, t, r.path, false);
        System.out.println("搜索访问结点数：" + visited[0]);
    }

    

    
      static Result dijkstra(int s, int t, int[] visited) {
        int[] dist = new int[n];
        Arrays.fill(dist, INF);
        int[] prev = new int[n];
        Arrays.fill(prev, -1);
        boolean[] done = new boolean[n];

        dist[s] = 0;
        int count = 0;

        for (int step = 0; step < n; step++) {
            int u = -1;
            for (int i = 0; i < n; i++) {
                if (!done[i] && dist[i] < INF && (u == -1 || dist[i] < dist[u])) {
                    u = i;
                }
            }
            if (u == -1) break;

            done[u] = true;
            count++;
            if (u == t) break;

            for (int[] e : adj.get(u)) {
                int v = e[0];
                int w = e[1];
                if (!done[v] && dist[u] + w < dist[v]) {
                    dist[v] = dist[u] + w;
                    prev[v] = u;
                }
            }
        }
        visited[0] = count;

        if (dist[t] >= INF) return null;
        return makeResult(prev, s, t, dist[t]);
    }


    static void queryDijkstra(Scanner sc) {
        int s = readStation(sc, "起点");
        if (s < 0) return;
        int t = readStation(sc, "终点");
        if (t < 0) return;
        if (s == t) {
            System.out.println("起点和终点相同。");
            return;
        }
        int[] visited = new int[1];
        Result r = dijkstra(s, t, visited);
        if (r == null) {
            System.out.println("两站之间不可达（可能有故障）。");
            return;
        }
        System.out.println();
        System.out.println("【运行时间最短路径 · Dijkstra】");
        printResult(s, t, r.path, false);
        System.out.println("搜索访问结点数：" + visited[0]);
    }

    static void queryMinTransfer(Scanner sc) {
        System.out.println("这个功能还没完成，请先完成第 6 步。");
    }

    static void queryMinTimeWithTransfer(Scanner sc) {
        System.out.println("这个功能还没完成，请先完成第 6 步。");
    }

    static void showFaultEffect() {
        String[][] pairs = {{"新街口", "禄口机场"}, {"新街口", "百家湖"}, {"南京站", "南京南站"}};
        System.out.println("故障后典型路径：");
        for (String[] p : pairs) {
            int a = findByName(p[0]);
            int b = findByName(p[1]);
            if (a < 0 || b < 0) continue;
            if (down[a] || down[b]) {
                System.out.println("  " + p[0] + " → " + p[1] + "：起点或终点已停运");
                continue;
            }
            int[] visited = new int[1];
            Result r = bfs(a, b, visited);
            if (r == null) {
                System.out.println("  " + p[0] + " → " + p[1] + "：不可达");
            } else {
                System.out.println("  " + p[0] + " → " + p[1] + "：可达，" + r.path.length + " 站，"
                        + pathTime(r.path, true) + " 分钟");
            }
        }
    }

    static void faultMenu(Scanner sc) {
        
        while (true) {
            System.out.println();
            System.out.println("-------- 连通性分析与故障模拟 --------");
            System.out.println("  1. 查看当前路网连通分量");
            System.out.println("  2. 模拟站点故障（关闭一个站）");
            System.out.println("  3. 模拟区间故障（关闭相邻两站之间的线路）");
            System.out.println("  4. 恢复全部线路");
            System.out.println("  5. 查询两站是否连通");
            System.out.println("  0. 返回主菜单");
            System.out.print("请选择：");
            int c = readInt(sc);
            if (c == 0) return;

            if (c == 1) {
                showComponents();
            } else if (c == 2) {
                int id = readStation(sc, "要关闭的站点");
                if (id < 0) continue;
                down[id] = true;
                buildGraph();
                System.out.println();
                System.out.println(">>> 已模拟站点故障：" + name.get(id));
                showComponents();
                showFaultEffect();
            } else if (c == 3) {
                int a = readStation(sc, "区间一端的站点");
                if (a < 0) continue;
                int b = readStation(sc, "区间另一端的站点");
                if (b < 0) continue;
                if (lineOf(a, b) < 0) {
                    System.out.println("这两个站不是相邻站，没有直接相连的区间。");
                    continue;
                }
                downA = a;
                downB = b;
                buildGraph();
                System.out.println();
                System.out.println(">>> 已模拟区间故障：" + name.get(a) + " — " + name.get(b));
                showComponents();
                showFaultEffect();
            } else if (c == 4) {
                resetFault();
                System.out.println("已恢复全部线路。");
                showComponents();
            } else if (c == 5) {
                int a = readStation(sc, "起点");
                if (a < 0) continue;
                int b = readStation(sc, "终点");
                if (b < 0) continue;
                if (down[a] || down[b]) {
                    System.out.println("起点或终点已停运，不可乘车。");
                    continue;
                }
                int[] visited = new int[1];
                Result r = bfs(a, b, visited);
                if (r == null) {
                    System.out.println("结果：不可达");
                } else {
                    System.out.println("结果：可达，" + r.path.length + " 站，"
                            + pathTime(r.path, true) + " 分钟");
                }
            }
        }
    }

    /**
     * 用邻接矩阵做广度优先搜索，求经过站数最少的路径。
     * 逻辑和 bfs 一样，只是找邻居时扫描矩阵的一整行。
     */
    static Result bfsMatrix(int s, int t, int[] visited) {
        int[] prev = new int[n];
        Arrays.fill(prev, -1);
        boolean[] seen = new boolean[n];
        ArrayDeque<Integer> queue = new ArrayDeque<>();

        queue.addLast(s);
        seen[s] = true;
        int count = 0;

        while (!queue.isEmpty()) {
            int u = queue.pollFirst();
            count++;
            if (u == t) break;

            for (int v = 0; v < n; v++) {
                if (matrix[u][v] > 0 && !seen[v]) {
                    seen[v] = true;
                    prev[v] = u;
                    queue.addLast(v);
                }
            }
        }
        visited[0] = count;

        if (!seen[t]) return null;
        return makeResult(prev, s, t, 0);
    }


    static class Result{
        int[] path;
        int visited;
        int cost;
    }

    static int[] toArray(ArrayList<Integer> list) {
        int[] a = new int[list.size()];
        for (int i = 0; i < list.size(); i++) {
            a[i] = list.get(i);
        }
        return a;
    }

    static Result makeResult(int[] prev, int s, int t, int cost){
        ArrayList<Integer> list = new ArrayList<>();
        int cur = t;
        while(cur != -1){
            list.add(cur);
            if(cur == s) break;
            cur = prev[cur];
        }
        if(list.get(list.size()-1) != s){
            return null;
        }
        Collections.reverse(list);
        Result r = new Result();
        r.path = toArray(list);
        r.cost = cost;
        return r;
    }

    static int countTransfers(int[] path) {
        int c = 0;
        for (int i = 1; i + 1 < path.length; i++) {
            int l1 = lineOf(path[i - 1], path[i]);
            int l2 = lineOf(path[i], path[i + 1]);
            if (l1 != l2) c++;
        }
        return c;
    }

     static int pathTime(int[] path, boolean withTransfer) {
        int sum = 0;
        for (int i = 0; i + 1 < path.length; i++) {
            int l = lineOf(path[i], path[i + 1]);
            if (l >= 0) sum += LINE_TIME[l];
        }
        if (withTransfer) sum += countTransfers(path) * TRANSFER_TIME;
        return sum;
    }

    static String transferText(int[] path) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i + 1 < path.length; i++) {
            int l1 = lineOf(path[i - 1], path[i]);
            int l2 = lineOf(path[i], path[i + 1]);
            if (l1 != l2) {
                if (sb.length() > 0) sb.append("，");
                sb.append(name.get(path[i]))
                  .append("（").append(LINE_NAME[l1]).append("换").append(LINE_NAME[l2]).append("）");
            }
        }
        return sb.toString();
    }

    static void printSegments(int[] path) {
        int i = 0;
        while (i < path.length - 1) {
            int l = lineOf(path[i], path[i + 1]);
            int j = i;
            while (j < path.length - 1 && lineOf(path[j], path[j + 1]) == l) {
                j++;
            }
            int stops = j - i;
            System.out.println("  " + LINE_NAME[l] + "：" + name.get(path[i]) + " → " + name.get(path[j])
                    + "（" + stops + " 个区间，" + stops * LINE_TIME[l] + " 分钟）");
            i = j;
        }
    }

    static void printResult(int s, int t, int[] path, boolean withTransfer) {
        System.out.println();
        System.out.println("起点：" + name.get(s) + "    终点：" + name.get(t));
        System.out.println("经过站数：" + path.length + " 站（含起终点，" + (path.length - 1) + " 个区间）");
        System.out.println("换乘次数：" + countTransfers(path) + " 次");
        if (countTransfers(path) > 0) {
            System.out.println("换乘站点：" + transferText(path));
        }
        String timeNote = withTransfer ? "（含换乘时间）" : "（不含换乘时间）";
        System.out.println("预计时间：" + pathTime(path, withTransfer) + " 分钟" + timeNote);
        System.out.println("乘车路线：");
        printSegments(path);
        System.out.print("完整路径：");
        for (int i = 0; i < path.length; i++) {
            if (i > 0) System.out.print(" → ");
            System.out.print(name.get(path[i]));
        }
        System.out.println();
    }

    


public static void main(String[] args) {
        System.out.println("正在加载南京地铁数据...");
        initData();
        resetFault();

        int[] comp = new int[n];
        int components = countComponents(comp);
        System.out.println("路网规模：" + n + " 个站点、" + L + " 条线路、"
                + countTransferStations() + " 个换乘站");
        System.out.println("连通性检查：" + components + " 个连通分量"
                + (components == 1 ? "（整个路网连通）" : "（路网不连通）"));

        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.println();
            System.out.println("============== 南京地铁路径查询系统 ==============");
            System.out.println("  1. 查看路网（线路 / 站点编号 / 换乘站）");
            System.out.println("  2. 查询经过站数最少的路径（BFS）");
            System.out.println("  3. 查询运行时间最短的路径（Dijkstra）");
            System.out.println("  4. 查询换乘次数最少的路径");
            System.out.println("  5. 查询总时间最短的路径（含换乘时间）");
            System.out.println("  6. 连通性分析与故障模拟");
            System.out.println("  7. 堆优化 Dijkstra 查询");
            System.out.println("  0. 退出");
            System.out.print("请选择：");
            int c = readInt(sc);

            if (c == 0) {
                System.out.println("再见！");
                break;
            } else if (c == 1) {
                showNetwork();
            } else if (c == 2) {
                queryBFS(sc);
            } else if (c == 3) {
                queryDijkstra(sc);
            } else if (c == 4) {
                queryBFSMatrix(sc);
            } else if (c == 5) {
                faultMenu(sc);
            }  else {
                System.out.println("没有这个选项，请重新选择。");
            }
        }
    }
}
