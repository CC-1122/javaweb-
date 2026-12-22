"""Run locally with --defaults-file pointing to the local MySQL client configuration."""
import argparse, base64, json, os, subprocess, urllib.request, urllib.error
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument('--defaults-file', type=Path, required=True)
parser.add_argument('--mysql', default=r'C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe')
args = parser.parse_args()
password = os.getenv('SENZHI_NEO4J_PASSWORD') or (
    Path(os.environ['LOCALAPPDATA']) / 'SenzhiGraphLocal/neo4j-password.txt').read_text().strip()


def select(sql):
    cmd = [args.mysql, '--defaults-file='+str(args.defaults_file.resolve(strict=True)),
           '--protocol=TCP','--host=127.0.0.1','--port=33199','--default-character-set=utf8mb4',
           '-BN','--raw','senzhi_platform','-e',sql]
    return [json.loads(row) for row in subprocess.check_output(cmd).decode('utf8').split('\n') if row.strip()]


def query(statement, **params):
    body = json.dumps(dict(statement=statement, parameters=params)).encode()
    req = urllib.request.Request('http://127.0.0.1:7474/db/neo4j/query/v2', body, {
        'Content-Type':'application/json','Accept':'application/json',
        'Authorization':'Basic '+base64.b64encode(('neo4j:'+password).encode()).decode()})
    try:
        with urllib.request.build_opener(urllib.request.ProxyHandler({})).open(req, timeout=60) as resp:
            data = json.load(resp)
    except urllib.error.HTTPError as exc:
        raise RuntimeError(exc.read().decode()[:650]) from None
    if data.get('errors'):
        raise RuntimeError(str(data['errors'])[:650])
    return data['data']['values']


query("CREATE CONSTRAINT senzhi_node IF NOT EXISTS FOR (n:KG) REQUIRE n.key IS UNIQUE")
query("CREATE CONSTRAINT senzhi_meta IF NOT EXISTS FOR (m:KGMeta) REQUIRE m.key IS UNIQUE")
first = not query("MATCH (m:KGMeta {key:'senzhi', initialized:true}) RETURN m.value")
params = dict(
    species=select("""SELECT JSON_OBJECT('speciesId',species_id,'name',cn_name,'latinName',latin_name,
        'taxonId',taxon_id,'description',description) FROM biz_species WHERE deleted_flag=0 AND audit_status=1"""),
    taxa=select("""SELECT JSON_OBJECT('taxonId',taxon_id,'parentId',parent_id,'kingdom',category,'name',cn_name,
        'description',CONCAT_WS(' · ',`rank`,latin_name)) FROM taxon_node"""),
    observations=select("""SELECT JSON_OBJECT('obsId',o.obs_id,'speciesId',o.species_id,
        'name',CONCAT('公开观察 #',o.obs_id),'description',CONCAT_WS(' · ',s.cn_name,o.obs_date))
        FROM biz_observation o JOIN biz_species s ON s.species_id=o.species_id
        WHERE o.public_scope='PUBLIC' AND o.audit_status=1 AND o.deleted_flag=0
        AND s.deleted_flag=0 AND s.audit_status=1"""))
if not params['species'] or not params['taxa']:
    raise RuntimeError('Empty catalog. Check local MySQL before refreshing.')

# Single transaction; refresh generated edges only, never overwrite expert edits.
steps = [
    "MATCH (n:KG:Species) SET n.active=false",
    "MATCH (n:KG:Taxon) SET n.active=false",
    "MATCH (n:KG:Observation) DETACH DELETE n",
    "MATCH (:KG)-[r:BELONGS_TO|PARENT_OF]->(:KG) DELETE r",
    """UNWIND $taxa AS x MERGE (n:KG:Taxon {key:'T'+toString(x.taxonId)})
       SET n+=x,n.category='分类',n.type='TAXON',n.active=true""",
    """UNWIND $taxa AS x MATCH (c:KG {key:'T'+toString(x.taxonId)}),(p:KG {key:'T'+toString(x.parentId)})
       WHERE p.active MERGE (p)-[r:PARENT_OF]->(c) SET r.label='下级分类',r.auditStatus=1""",
    """UNWIND $species AS x MERGE (n:KG:Species {key:'S'+toString(x.speciesId)})
       SET n+=x,n.category='物种',n.type='SPECIES',n.active=true""",
    """UNWIND $species AS x MATCH (n:KG {key:'S'+toString(x.speciesId)}),(t:KG {key:'T'+toString(x.taxonId)})
       WHERE t.active MERGE (n)-[r:BELONGS_TO]->(t) SET r.label='归属分类',r.auditStatus=1""",
    """UNWIND $observations AS x MATCH (s:KG {key:'S'+toString(x.speciesId)}) WHERE s.active
       MERGE (n:KG:Observation {key:'O'+toString(x.obsId)})
       SET n+=x,n.category='观察',n.type='OBSERVATION',n.active=true
       MERGE (s)-[r:HAS_OBSERVATION]->(n) SET r.label='公开观察',r.auditStatus=1"""]
if first:
    params['entities'] = select("""SELECT JSON_OBJECT('entityId',entity_id,'entityType',entity_type,
         'name',name,'description',description,'source',source) FROM knowledge_entity""")
    relations = select("""SELECT JSON_OBJECT('relationId',relation_id,'subjectId',subject_id,
         'subjectType',subject_type,'objectId',object_id,'objectType',object_type,'relationType',relation_type,
         'source',source,'auditStatus',audit_status,'createdAt',DATE_FORMAT(created_at,'%Y-%m-%dT%H:%i:%s'))
         FROM knowledge_relation""")
    steps.append("""UNWIND $entities AS x MERGE (e:KG:Entity {key:'E'+toString(x.entityId)})
        SET e+=x,e.active=true,e.type='ENTITY',e.category=CASE x.entityType
        WHEN 'HABITAT' THEN '生境' WHEN 'BEHAVIOR' THEN '行为' WHEN 'FOOD' THEN '食物' ELSE '实体' END
        FOREACH (_ IN CASE x.entityType WHEN 'HABITAT' THEN [1] ELSE [] END | SET e:Habitat)""")
    types = {'HABITAT_IN':('HABITAT_IN','栖息于'),'栖息于':('HABITAT_IN','栖息于'),
             '分布于':('DISTRIBUTED_IN','分布于'),'BEHAVIOR':('HAS_BEHAVIOR','行为'),
             'EATS':('EATS','取食'),'天敌':('PREDATOR','天敌'),
             '食性':('DIET','食性'),'形态特征':('MORPHOLOGY','形态特征')}
    keys = {p + str(item[k]) for p, group, k in [('S','species','speciesId'),('E','entities','entityId')]
            for item in params[group]}
    for rel in relations:
        typ, rel['label'] = types.get(rel['relationType'], ('RELATED', rel['relationType']))
        pair = [dict(SPECIES='S',ENTITY='E')[rel[end+'Type']] + str(rel[end+'Id']) for end in ['subject','object']]
        if not set(pair) <= keys:
            raise ValueError('Missing endpoint for relation ' + str(rel['relationId']))
        params.setdefault(typ, []).append(dict(a=pair[0], b=pair[1], props=rel))
    for typ in sorted({v[0] for v in types.values()} | {'RELATED'}):
        if typ in params:
            steps.append("""UNWIND $%s AS x MATCH (a:KG {key:x.a}),(b:KG {key:x.b})
               MERGE (a)-[r:%s {relationId:x.props.relationId}]->(b) SET r+=x.props""" % (typ,typ))
    params['maximum'] = max((r['relationId'] for r in relations),default=0)

statement = "MERGE (m:KGMeta {key:'senzhi'}) SET m.syncedAt=datetime() WITH m "
if first:
    statement += "WHERE coalesce(m.initialized,false)=false SET m.value=$maximum,m.initialized=true WITH m "
statement += "\n".join("CALL () { " + body + " RETURN count(*) AS n" + str(i) + " }" for i, body in enumerate(steps))
print('Sync', query(statement + '\nRETURN m.value', **params))
print(query('MATCH (n:KG) WHERE n.active RETURN n.type,count(n)'))
print(query('MATCH (:KG)-[r]->(:KG) RETURN type(r),count(r)'))
