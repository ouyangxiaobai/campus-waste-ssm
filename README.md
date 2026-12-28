# 高校垃圾分类管理系统（SSM）

[99源码网 · 高校垃圾分类管理系统](https://ym.maptoface.com/archives/57661)

系统面向校园垃圾分类场景，提供分类查询、垃圾袋订购、投放记录和商品兑换等功能。访客可浏览分类与物品详情，校园用户通过个人工作台查看购买和投放信息，管理员维护分类、用户和公告。

本仓库保留原站 Java 源码、JSP 页面和数据库结构。另附一个可独立执行的 MyBatis 查询示例，用八条模拟数据验证筛选和分页。下列图片来自原系统历史运行资料。

## 从分类浏览到个人工作台

![原系统垃圾袋列表](list.jpg)

**分类浏览**　左侧提供厨余垃圾、可回收物、有害垃圾和其它垃圾四个入口。右侧按图片和名称展示垃圾袋，点击条目进入详情。

![原系统可回收垃圾袋详情](detail.jpg)

**物品详情**　用户可核对类型、上架时间和单价，填写数量后发起订购。列表与详情分别对应 WebRoot/wangzhan 下的 shujulist.jsp 和 shujushow.jsp。

![原系统用户工作台](portal.jpg)

**个人工作台**　用户从左侧菜单查看购买信息、投放记录及兑换入口。此处展示的是用户登录后的菜单，管理员权限需另行核对。

## 工程结构和版本

| 路径 | 用途 |
| --- | --- |
| WebRoot | 原站 JSP 页面及 Web 配置 |
| src/com/action | 请求处理，包含 LoginAction、ShujuAction、SjleixingAction |
| src/com/model | Java 数据模型，示例使用 Shuju |
| src/com/mapper | MyBatis 接口及 SQL 映射 |
| conf | beans.xml、sqlMapConfig.xml 和数据库连接配置 |
| schema.sql、demo.sql | 19 张表的结构与独立查询样本 |
| demo/Campus.java | 命令行验证入口，直接执行映射查询并生成 HTML |

原站使用 Spring 3.2.0.RELEASE、MyBatis 3.2.7、MyBatis-Spring 1.2.2 和 Connector/J 5.1.7，完整清单见 [dependencies.txt](dependencies.txt)。恢复原站时需补齐依赖和静态资源，在本地配置 conf/jdbc.properties 的连接地址和账号，将 src、conf 加入应用类路径，以 WebRoot 为 Web 根目录部署到兼容 javax.servlet 的容器。不要提交凭据。

独立示例使用 MyBatis 3.5.19 和 Connector/J 8.0.28，从当前进程读取 SHOP_URL、SHOP_USER 和 SHOP_PASSWORD，无需启动原站。原站的 sjleixingId 表示类型，示例临时借用此字段表示校园分区。分区名称仅用于测试。

## 六组查询的预期结果

| 条件 | 预期结果 |
| --- | --- |
| 不设条件 | 全部 8 条 |
| 名称包含“纸” | 编号 1、3、4、6 |
| 教学楼 | 旧试卷纸、饮料瓶、草稿纸 |
| 教学楼且名称包含“纸” | 编号 1、4 |
| 名称包含“纸”，每页两条，第 2 页 | 编号 4、6 |
| 食堂且名称包含“纸” | 0 条 |

## 从结果回到代码

在 src/com/mapper/ShujuMapper.xml 中找到 selectAll。空名称不添加名称条件，分区值为 null 时跳过类型判断。两者都有值时使用 AND。整理版用参数绑定和 CONCAT 构造包含匹配，示例只传入普通汉字。

    SELECT shujuId, shujuName FROM t_shuju WHERE shujuName LIKE '%纸%' AND sjleixingId = 1 ORDER BY shujuId;

分页条件由 rows 控制。rows 为零时跳过 LIMIT，因此第一组查询能看到完整的八条记录。这里 page 表示偏移量。页码从一开始时，偏移量等于（页码减一）乘以每页条数。第 2 页每页 2 条和直接传入页码恰巧都会得到 2，换成第 1 页就能看出区别。

## 一个容易漏掉的测试

在只搜纸的第二页加上教学楼条件。如果仍然跳过两条，恰好会跳过仅有的两个结果。界面上看起来和食堂的空结果一样。筛选条件变化时把偏移量重置为零，再判断是否提示没有记录。

## 本地复现六组查询

准备 JDK 8、MySQL 5.7。使用隔离的空数据库，在项目根目录启动 MySQL 客户端并依次执行以下语句。

```sql
CREATE DATABASE gxljfl_demo CHARACTER SET utf8mb4;
USE gxljfl_demo;
SOURCE schema.sql
SOURCE demo.sql
```

给本地演示用户授予该库的 SELECT 权限。用 Maven 获取两个依赖，将它们放在项目根目录的 lib 目录。以下命令在 Windows PowerShell 中执行。

```powershell
mvn dependency:copy "-Dartifact=org.mybatis:mybatis:3.5.19" "-DoutputDirectory=lib"
mvn dependency:copy "-Dartifact=mysql:mysql-connector-java:8.0.28" "-DoutputDirectory=lib"
New-Item -ItemType Directory -Force build
javac -encoding UTF-8 -proc:none -cp "lib/*" -d build demo/Campus.java src/com/model/Shuju.java src/com/mapper/ShujuMapper.java
$env:SHOP_URL='jdbc:mysql://127.0.0.1:3306/gxljfl_demo?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8'
$cred=Get-Credential -Message '本地只读账户'
$env:SHOP_USER=$cred.UserName
$env:SHOP_PASSWORD=$cred.GetNetworkCredential().Password
java -cp "build;src;lib/*" Campus
Remove-Item Env:SHOP_PASSWORD
Start-Process ./result1.html
```

程序逐组断言编号和顺序，成功后生成 result1.html 至 result6.html。若查询报映射缺失，检查运行时类路径是否包含 src。若断言失败，先核对是否在空库中只导入一次模拟数据。

## 发布范围与许可

实测范围为独立示例的编译、数据库查询和六组结果核对。原站登录、上传、订购、投放与兑换流程未做端到端验证。

schema.sql 仅包含 19 张表的结构，demo.sql 写入八条模拟物品。src 为 Java 业务代码和 MyBatis 映射，WebRoot 保留 JSP 供阅读。原工程依赖文件名列于 dependencies.txt，未附旧版二进制库、原始业务记录、用户文件、部分静态资源及本机数据库工具。没有预置登录账户。上面的步骤运行查询报告，完整网站仍需补齐依赖与资源。请仅在本机隔离环境中学习。

自有代码按 MIT 许可开放，详见 LICENSE。第三方代码及生成代码保留原有声明。
