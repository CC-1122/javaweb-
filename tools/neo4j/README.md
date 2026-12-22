# 森知本地知识图谱

本机网站使用 Java 8、Tomcat 9 和 Spring MVC。Neo4j Community 5.26.29 使用独立的 Java 21，仅监听本机。图谱查询由 KnowledgeController 交给 KnowledgeGraphService，再由 KnowledgeGraphRepository 通过 Neo4jClient 调用 Query API。问答中的实体匹配也读取 Neo4j。物种档案、登录、收藏等原有模块继续使用 MySQL。

## 启动与同步

在本机课设目录双击「启动森知-Neo4j本地版.cmd」，等待图谱页打开。启动器复用原本地 MySQL 实例，启动已打包的网站，不会自动编译源码。网站地址为 http://127.0.0.1:38089/senzhi-platform/page/knowledge/graph 。

Neo4j 用户为 neo4j。本机密码由 SENZHI_NEO4J_PASSWORD 或当前用户的 %LOCALAPPDATA%\SenzhiGraphLocal\neo4j-password.txt 提供。请勿把密码放进仓库或截图。

运行 Python 3 脚本 sync_graph.py 时，传入 --defaults-file 并指定本地 MySQL 客户端配置文件。脚本固定读取本机 33199 端口的 senzhi_platform，写入本机 7474 端口的 neo4j 库。

- 第一次导入时将 knowledge_entity 和 knowledge_relation 中的记录转换为图节点和有方向的关系。KGMeta.initialized 标记导入完成。
- 后续双击「同步森知本地图谱数据.cmd」更新已审核物种、分类和已审核公开观察的摘要。物种变更、观察公开范围变化或删除后应立即同步，完成前图谱显示的是上次同步的数据。脚本不会覆盖 Neo4j 中维护的知识关系。
- 公开摘要只含观察编号、关联物种和日期。原观察详情页的访问权限保持不变。

## 验证图谱

默认总览展示已有知识关系和它们连接的节点。物种和实体输入框支持名称和编号。两栏都填时只查询直接相连的关系。点击物种节点可查看详情、关联和同生境物种。输入喜鹊可以看到公开观察摘要。分类节点可进入对应图鉴。

在 http://127.0.0.1:7474/browser/ 连接本机 bolt://127.0.0.1:7687 并运行下面的 Cypher。

```cypher
MATCH p=(s:Species {key:'S4'})-[:HABITAT_IN|DISTRIBUTED_IN]->(h:Habitat)
        <-[:HABITAT_IN|DISTRIBUTED_IN]-(other:Species)
WHERE s.active AND other.active AND other <> s
RETURN p
```

关系维护沿用专家和管理员权限。POST /api/knowledge/relation 使用原表单参数，PUT /api/knowledge/relation/{id} 提交含 subjectType、subjectId、relationType、objectType、objectId 的 JSON，DELETE /api/knowledge/relation/{id} 删除指定业务关系。分类和观察关系由同步脚本管理。

在 ssm-skeleton 目录运行 mvn test。要运行本地图数据库集成测试，先在当前 PowerShell 会话设置 $env:SENZHI_TEST_GRAPH='true'，测试会在显式事务内验证新增、重复检查、编辑和删除，最后回滚。
