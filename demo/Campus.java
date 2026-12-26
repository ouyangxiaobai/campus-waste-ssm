import com.mapper.ShujuMapper;
import com.model.Shuju;
import java.nio.file.*;
import java.util.*;
import org.apache.ibatis.session.*;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;

public class Campus {
    static final String[] groups={"全部","教学楼","宿舍区","食堂"};
    static final String[] names={"全部记录","名称含纸","教学楼","教学楼 · 纸","纸 · 第二页","食堂 · 纸"};
    static final int[] areas={0,0,1,1,0,3};
    static final int[][] expected={{1,2,3,4,5,6,7,8},{1,3,4,6},{1,2,4},{1,4},{4,6},{}};
    public static void main(String[] args) throws Exception {
        UnpooledDataSource ds=new UnpooledDataSource("com.mysql.cj.jdbc.Driver",System.getenv("SHOP_URL"),System.getenv("SHOP_USER"),System.getenv("SHOP_PASSWORD"));
        Configuration cfg=new Configuration(new Environment("demo",new JdbcTransactionFactory(),ds));
        cfg.addMapper(ShujuMapper.class);
        try(SqlSession session=new SqlSessionFactoryBuilder().build(cfg).openSession()){
            ShujuMapper mapper=session.getMapper(ShujuMapper.class);
            for(int n=0;n<6;n++){
                Shuju filter=new Shuju();
                String keyword=n==0||n==2?"":"纸";
                filter.setShujuName(keyword);
                if(areas[n]>0)filter.setSjleixingId(areas[n]);
                int offset=n==4?2:0, size=n==4?2:0;
                List<Shuju> items=mapper.selectAll(filter,offset,size,null,null,null,null);
                int[] actual=items.stream().mapToInt(Shuju::getShujuId).toArray();
                System.out.println(names[n]+Arrays.toString(actual));
                if(!Arrays.equals(actual,expected[n]))throw new AssertionError("请检查模拟库");
                StringBuilder page=new StringBuilder("<meta charset=utf-8><style>body{background:#edf5ef;margin:50px;font:24px 'Microsoft YaHei';color:#173e36}header{color:#15735b;letter-spacing:3px}h1{margin:20px 0}strong{float:right;color:#15735b}section{background:white;border-radius:20px;padding:20px 34px;margin-top:30px}p{display:grid;grid-template-columns:20% 40% 40%;padding:10px;margin:0;border-bottom:1px solid #edf5ef}p:first-child{color:#15735b}</style>");
                page.append("<header>高校垃圾分类　 /　 模拟记录查询　　0"+(n+1)+" / 06</header><h1>"+names[n]+"<strong>"+items.size()+" 条</strong></h1>");
                page.append("名称　"+(keyword.isEmpty()?"不限":keyword)+"　　 分区　"+groups[areas[n]]+"　　 跳过　"+offset+" 条　　 数量　"+(size==0?"不限":size));
                page.append("<section><p><span>编号</span><span>物品</span><span>演示分区</span></p>");
                for(Shuju row:items)page.append("<p><span>"+row.getShujuId()+"</span><span>"+row.getShujuName().replace("&","&amp;").replace("<","&lt;")+"</span><span>"+groups[row.getSjleixingId()]+"</span></p>");
                if(items.isEmpty())page.append("<h2>没有符合条件的记录</h2>请尝试清除名称或分区条件。");
                Files.write(Paths.get("result"+(n+1)+".html"),page.append("</section>").toString().getBytes("UTF-8"));
            }
        }
    }
}
