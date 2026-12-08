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


    public static void main(String[] args) {
        System.out.println("正在加载南京地铁数据...");
        initData();
        resetFault();
        System.out.println("路网规模：" + n + " 个站点、" + L + " 条线路");

        int[] comp = new int[n];
        int components = countComponents(comp);
        System.out.println("连通性检查：" + components + " 个连通分量");
    }
}