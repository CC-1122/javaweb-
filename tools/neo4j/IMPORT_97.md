# 森知知识图谱增量导入（97 条）

## 范围

此包来自本机森知 Neo4j 的一次导出。共 20 个物种（S11–S30）、79 个目标实体（E1、E5、E6–E82）、97 条关系（21–117）。基础图谱已有 E1 城市公园和 E5 植物种子时，新增实体应为 77 个。保留原编号、方向、来源、证据和创建时间。未导出分类节点、分类关系、观察记录、收藏、密码或网页代码。脚本不连接 MySQL。

包含 24 条栖息于、24 条分布于、20 条形态特征、13 条行为、6 条取食、4 条生态习性、3 条物候、2 条花期和 1 条生态作用。档案内容按本地记录保留，未做独立科学审定。

## 运行前

在目标 Neo4j 所在主机上执行。需要 Python 3.8 或以上版本、启用 Query API v2 的 Neo4j（本地验证版本为 5.26.29）。不需要 pip 或 APOC。使用服务器本机的 127.0.0.1，默认端口 7474、数据库 neo4j、用户 neo4j，可用 --port、--database、--user 调整。脚本提示时输入密码，也可使用本机环境变量 SENZHI_NEO4J_PASSWORD。不要把密码写进命令或文件。应先确认目标库、做好备份，并在没有其他人编辑图谱时导入。

如果还不知道服务器是否安装 Neo4j，可在具有权限的服务器终端执行以下只读检查。查不到 systemd 服务时还需核实是否为容器或解压版。

```sh
command -v neo4j
systemctl show neo4j.service -p LoadState -p ActiveState
command -v docker && docker ps -a --format '{{.Image}} {{.Names}}' | grep -i neo4j
```

## 已有森知基础图谱时

解压后在 import_97.py 和 relations_97.json 所在目录执行。先运行只读检查。

```sh
python3 import_97.py --check
```

检查通过且确认允许写入目标库后，再运行以下两条命令。只有 --apply 会发起写入。

```sh
python3 import_97.py --apply
python3 import_97.py --verify
```

标准基础图谱应有 KGMeta 节点（key 为 senzhi 且 initialized 为 true）和 S11 到 S30 的物种。脚本按编号和名称核对实体，按编号、端点、类型及属性核对关系。已有相同关系会跳过。有冲突时停止，请先核对冲突记录，不要删除原有记录来绕过检查。新增节点、关系和关系编号计数器在同一事务中写入，提交前复核。计数器至少为 117，不会降低已有更大值。连接中断时先执行 --verify 确认结果。

## 仅用于独立演示库的可选方式

只有在明确需要将这批数据单独导入空白演示库时才使用此方式。它允许补建缺失的 20 个物种端点和 79 个实体，用于验证 97 条关系。它没有原来的 20 条知识关系、其他物种或公开观察，也不会把库标记为已完成基础初始化。正式环境应先初始化基础图谱，再执行上一节的默认导入。不要在增量导入后再用旧脚本做首次初始化，以免重置计数器。

```sh
python3 import_97.py --check --seed-missing
python3 import_97.py --apply --seed-missing
python3 import_97.py --verify
```

## 在 Neo4j Browser 中核对

以下查询应返回 20 个物种、79 个实体、97 条关系和 97 个不同的关系编号。它不会更改数据。

```cypher
MATCH (s:KG:Species)-[r]->(e:KG:Entity)
WHERE r.relationId >= 21 AND r.relationId <= 117
RETURN count(DISTINCT s) AS species, count(DISTINCT e) AS entities,
       count(r) AS links, count(DISTINCT r.relationId) AS ids
```
