# 高校垃圾分类管理系统｜SSM 组合查询实验

[99源码网 · 项目介绍](https://ym.maptoface.com/archives/57661)

下面六张图来自新增的本地查询报告。Java 调用项目里的 ShujuMapper.selectAll，读取 MySQL 模拟库。演示把 sjleixingId 映射为三个校园分区，仅用于说明筛选逻辑。原站登录、上传和后台操作未联调。

## 1　搜到四条，为什么只剩两条？

![先把筛选条件全部清空](docs/1.jpg)

先看八条模拟记录。把类型编号临时用作校园分区，分别代表教学楼、宿舍区和食堂。记住第一条旧试卷纸，后面会再看到它。

## 2　只输入一个「纸」字

![名称查询保留四条](docs/2.jpg)

旧试卷纸、快递纸箱、草稿纸和纸袋都出现了。关键词在开头、中间或末尾都能匹配。四条记录的编号是 1、3、4、6。

## 3　换成只查教学楼

![分区查询留下三条](docs/3.jpg)

清空关键词，单独选择教学楼。这次有旧试卷纸、饮料瓶和草稿纸。饮料瓶也在列表里，说明这一步筛的是分区。

## 4　两个条件一起用

![两组编号取交集](docs/4.jpg)

保留教学楼，再输入纸。饮料瓶的名称不匹配，快递纸箱和纸袋又属于宿舍区。只有编号 1 和 4 同时满足两项条件。

## 5　第二页从哪一条开始？

![偏移量按筛选结果计算](docs/5.jpg)

清除分区，只搜纸。每页显示两条，第一页是 1 和 3，跳过这两条后才轮到 4 和 6。翻页时要跳过匹配过的记录。

## 6　空列表也有用

![零条结果也要能解释](docs/6.jpg)

换到食堂再搜纸，结果是零条。清除关键词就能看到果皮和菜叶。页面保留筛选条件，方便判断是哪一步缩小了范围。


## 从结果回到代码

在 src/com/mapper/ShujuMapper.xml 中找到 selectAll。空名称不添加名称条件，分区值为 null 时跳过类型判断。两者都有值时使用 AND。整理版用参数绑定和 CONCAT 构造包含匹配，示例只传入普通汉字。

    SELECT shujuId, shujuName FROM t_shuju WHERE shujuName LIKE '%纸%' AND sjleixingId = 1 ORDER BY shujuId;

分页条件由 rows 控制。rows 为零时跳过 LIMIT，因此第一张图能看到完整的八条记录。这里 page 表示偏移量。页码从一开始时，偏移量等于（页码减一）乘以每页条数。第 2 页每页 2 条和直接传入页码恰巧都会得到 2，换成第 1 页就能看出区别。

## 一个容易漏掉的测试

在只搜纸的第二页加上教学楼条件。如果仍然跳过两条，恰好会跳过仅有的两个结果。界面上看起来和食堂的空结果一样。筛选条件变化时把偏移量重置为零，再判断是否提示没有记录。

## 本地复现六组查询

准备 JDK 8、MySQL 5.7。使用隔离的空数据库，在项目根目录启动 MySQL 客户端并依次执行以下语句。

    CREATE DATABASE gxljfl_demo CHARACTER SET utf8mb4;
    USE gxljfl_demo;
    SOURCE schema.sql
    SOURCE demo.sql

给本地演示用户授予该库的 SELECT 权限。用 Maven 获取两个依赖，将它们放在项目根目录的 lib 目录。以下命令在 Windows PowerShell 中执行。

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

程序逐组断言编号和顺序，成功后生成 result1.html 至 result6.html。若查询报映射缺失，检查运行时类路径是否包含 src。若断言失败，先核对是否在空库中只导入一次模拟数据。

## 发布范围与许可

schema.sql 仅包含 19 张表的结构，demo.sql 写入八条模拟物品。src 为 Java 业务代码和 MyBatis 映射，WebRoot 保留 JSP 供阅读。原工程依赖文件名列于 dependencies.txt，未附旧版二进制库、原始业务记录、用户文件、部分静态资源及本机数据库工具。没有预置登录账户。上面的步骤运行查询报告，完整网站仍需补齐依赖与资源。请仅在本机隔离环境中学习。

自有代码按 MIT 许可开放，详见 LICENSE。第三方代码及生成代码保留原有声明。
