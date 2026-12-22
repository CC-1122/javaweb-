#!/usr/bin/env python3
"""Import only the 97 Senzhi relationships. Python 3.8+, Neo4j Query API v2."""
import argparse
import base64
import getpass
import hashlib
import json
import os
from pathlib import Path
import re
import sys
import urllib.error
import urllib.request

CHECKSUM = '95f887e787d8a0a54e5130d8a463ecc88f6a79885b77ba04140bcc0644b81781'
KINDS = {'HABITAT_IN', 'DISTRIBUTED_IN', 'EATS', 'HAS_BEHAVIOR', 'MORPHOLOGY', 'RELATED'}


def require(ok, msg):
    if not ok:
        raise ValueError(msg)


def read_data():
    path = Path(__file__).with_name('relations_97.json')
    data = json.loads(path.read_text(encoding='utf-8-sig'))
    content = json.dumps(data, sort_keys=True, ensure_ascii=False, separators=(',', ':')).encode()
    require(hashlib.sha256(content).hexdigest() == CHECKSUM, '数据文件校验失败，请使用原始导出文件')
    require(len(data['relations']) == 97 and all(r['kind'] in KINDS for r in data['relations']),
            '关系数量或类型异常')
    return data


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


class Database:
    def __init__(self, args):
        require(0 < args.port < 65536, '端口无效')
        require(re.fullmatch('[a-zA-Z0-9_.-]+', args.database), '数据库名无效')
        self.url = 'http://127.0.0.1:{}/db/{}/query/v2/tx'.format(args.port, args.database)
        pwd = os.getenv('SENZHI_NEO4J_PASSWORD') or getpass.getpass('Neo4j 密码：')
        require(pwd, '缺少密码')
        auth = base64.b64encode((args.user+':'+pwd).encode()).decode()
        self.headers = {'Authorization': 'Basic '+auth, 'Content-Type': 'application/json',
                        'Accept': 'application/json'}
        self.http = urllib.request.build_opener(urllib.request.ProxyHandler({}), NoRedirect())
        self.tx = ''

    def request(self, path, method='POST', statement=None, **params):
        body = json.dumps(dict(statement=statement, parameters=params)).encode() if statement else None
        req = urllib.request.Request(self.url+path, body, self.headers, method=method)
        try:
            with self.http.open(req, timeout=60) as resp:
                reply = json.loads(resp.read() or b'{}')
        except urllib.error.HTTPError as exc:
            raise ValueError('Neo4j HTTP {}，请检查认证、数据库名和 Query API v2。{}'.format(
                exc.code, exc.read().decode(errors='replace')[:300])) from None
        if reply.get('errors'):
            raise ValueError(str(reply['errors'])[:400])
        return reply

    def begin(self):
        res = self.request('', statement='RETURN 1')
        key = res['transaction']['id']
        require(re.fullmatch('[a-zA-Z0-9_-]+', key), '事务编号无效')
        self.tx = '/'+key

    def run(self, statement, **params):
        return self.request(self.tx, statement=statement, **params)['data']['values']

    def rollback(self):
        if self.tx:
            self.request(self.tx, 'DELETE')
            self.tx = ''

    def commit(self):
        self.request(self.tx+'/commit')
        self.tx = ''


def inspect(db, data):
    """Refuse mismatched keys, duplicate semantic entities and parallel duplicate records."""
    missing = {'species': [], 'entities': [], 'relations': []}
    for group, label, field in [('species', 'Species', 'speciesId'), ('entities', 'Entity', 'entityId')]:
        nodes = data[group]
        expected = {n['key']: n for n in nodes}
        seen = set()
        # Check both identities. Other nodes such as Observation may also carry speciesId.
        rows = db.run("""UNWIND $items AS x MATCH (n:KG)
            WHERE n.key=x.key OR (n:%s AND (n.%s=x.%s OR
              (n.name=x.name AND coalesce(n.entityType,'')=coalesce(x.entityType,''))))
            RETURN x.key,labels(n),properties(n)""" % (label, field, field), items=nodes)
        for key, labels, n in rows:
            item = expected[key]
            keys = ('key', field, 'type', 'active', 'name', 'entityType', 'category')
            require(key not in seen and label in labels and all(n.get(k)==item.get(k) for k in keys),
                    '节点编号或同名实体冲突：{} {}'.format(key, item['name']))
            if n.get('entityType') == 'HABITAT':
                require('Habitat' in labels, '已有生境节点缺少 Habitat 标签：'+key)
            if label == 'Species' and n.get('latinName') and item.get('latinName'):
                require(n['latinName']==item['latinName'], '物种学名冲突：'+key)
            seen.add(key)
        missing[group] = [n for n in nodes if n['key'] not in seen]

    by_id = {r['props']['relationId']:r for r in data['relations']}
    found = set()
    triples = {('S'+str(x['subjectId']), 'E'+str(x['objectId']), x['label'])
               for x in (r['props'] for r in data['relations'])}
    rows = db.run("""MATCH (a:KG)-[r]->(b:KG)
        WHERE r.relationId IN $ids OR (a.key IN $sources AND b.key IN $targets)
        RETURN a.key,b.key,type(r),properties(r)""", ids=list(by_id),
        sources=[s['key'] for s in data['species']], targets=[e['key'] for e in data['entities']])
    for a, b, kind, props in rows:
        rid = props.get('relationId')
        if rid not in by_id:
            require((a,b,props.get('label')) not in triples, '相同关系已使用其他编号：{} → {}'.format(a,b))
            continue
        item = by_id[rid]
        x = item['props']
        require(rid not in found and kind == item['kind'] and a == 'S'+str(x['subjectId'])
                and b == 'E'+str(x['objectId']) and all(props.get(k)==v for k,v in x.items()),
                '关系编号或内容冲突：{}'.format(rid))
        found.add(rid)
    missing['relations'] = [r for i,r in by_id.items() if i not in found]
    return missing


def insert(db, plan):
    for kind, label in [('species','Species'),('entities','Entity')]:
        if plan[kind]:
            statement = """UNWIND $items AS x CREATE (n:KG:%s) SET n=x
                FOREACH (_ IN CASE x.entityType WHEN 'HABITAT' THEN [1] ELSE [] END | SET n:Habitat)
                RETURN count(n)""" % label
            require(db.run(statement, items=plan[kind]) == [[len(plan[kind])]], '节点创建数量不符')
    for kind in sorted(KINDS):
        items = [r['props'] for r in plan['relations'] if r['kind']==kind]
        if items:
            rows = db.run("""UNWIND $items AS x
                MATCH (s:KG:Species {key:'S'+toString(x.subjectId)}),
                      (e:KG:Entity {key:'E'+toString(x.objectId)})
                CREATE (s)-[r:%s]->(e) SET r=x RETURN count(r)""" % kind, items=items)
            require(rows == [[len(items)]], '关系创建数量不符：'+kind)
    # Never move the application's ID allocator backwards.
    db.run("""MATCH (m:KGMeta {key:'senzhi'})
              SET m.value=CASE WHEN m.value<117 THEN 117 ELSE m.value END RETURN m.value""")


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--user', default='neo4j')
    p.add_argument('--database', default='neo4j')
    p.add_argument('--port', type=int, default=7474)
    p.add_argument('--seed-missing', action='store_true', help='允许补建所缺的物种端点，限独立演示库')
    mode = p.add_mutually_exclusive_group()
    mode.add_argument('--check', action='store_true', help='仅检查（默认）')
    mode.add_argument('--apply', action='store_true', help='检查后写入，冲突时回滚')
    mode.add_argument('--verify', action='store_true', help='仅校验完整性，缺记录则返回非零')
    args = p.parse_args()
    data = read_data()
    db = Database(args)
    db.begin()
    try:
        if args.apply:
            # Lock the same counter as the website's relation editor; no change during a dry run.
            db.run("""MERGE (m:KGMeta {key:'senzhi'}) SET m.value=coalesce(m.value,0)+0 RETURN m.value""")
        meta = db.run("MATCH (m:KGMeta {key:'senzhi'}) RETURN m.value,m.initialized")
        require(len(meta)<=1, 'KGMeta 记录重复，请先检查数据库')
        plan = inspect(db,data)
        print('待新增：物种 {}，知识实体 {}，关系 {}。已有相同关系 {}/97。'.format(
            len(plan['species']),len(plan['entities']),len(plan['relations']),97-len(plan['relations'])))
        if args.verify:
            require(not any(plan.values()) and meta and meta[0][0]>=117, '导入不完整或编号计数器异常')
            print('97 条关系及所有端点校验通过。')
            return
        require(not plan['species'] or args.seed_missing, '缺少物种，请先初始化基础图谱；独立演示库可显式使用 --seed-missing')
        require(args.seed_missing or (meta and meta[0][1] is True), '尚未初始化森知基础图谱')
        if not args.apply:
            print('检查通过，未写入。')
            return
        insert(db,plan)
        require(not any(inspect(db,data).values()), '写入后复核失败')
        db.commit()
        print('提交成功，97 条关系已全部核对。')
    finally:
        db.rollback()


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError, KeyError, IndexError, TypeError) as exc:
        sys.exit('导入未确认成功：{}。如连接中断，请先执行 --verify。'.format(exc))
