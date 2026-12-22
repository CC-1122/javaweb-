package com.senzhi.repository;

import com.fasterxml.jackson.databind.JsonNode;
import com.senzhi.entity.KnowledgeEntity;
import com.senzhi.entity.KnowledgeRelation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public class KnowledgeGraphRepository {
    @Autowired private Neo4jClient db;
    private static final String ENTITY = "e{.entityId,.name,.description,.entityType,.source}";
    private static final String REL = "r{.relationId,.subjectType,.subjectId,.objectType,.objectId," +
            ".relationType,.source,.auditStatus,.createdAt}";
    // 反向浏览也保留原箭头方向。只向页面传展示字段，避免暴露观察者和内部信息。
    private static final String PROJECT = " RETURN DISTINCT a{id:a.key,.name,.category,.type,.description,.kingdom}," +
            "r{.relationId,.label,source:startNode(r).key,target:endNode(r).key}," +
            "b{id:b.key,.name,.category,.type,.description,.kingdom}";
    private static final String SPECIES = "($sp='' OR a.key='S'+$sp OR " +
            "a.name CONTAINS $sp OR toLower(a.latinName) CONTAINS toLower($sp))";
    private static final String ENTITY_MATCH = "($en='' OR b.key='E'+$en OR b.name CONTAINS $en)";

    public List<KnowledgeEntity> entities(String type, String name) {
        Map<String,Object> p = new HashMap<>();
        p.put("type",type); p.put("name",name);
        JsonNode rows = db.query("MATCH (e:KG:Entity) WHERE e.active AND ($type='' OR e.entityType=$type) " +
                "AND e.name CONTAINS $name RETURN " + ENTITY + " ORDER BY e.entityId",p);
        List<KnowledgeEntity> result = new ArrayList<>();
        for (JsonNode row : rows) result.add(db.convert(row.get(0), KnowledgeEntity.class));
        return result;
    }

    public JsonNode detail(int id) {
        return db.query("MATCH (e:KG:Entity {key:$key}) WHERE e.active OPTIONAL MATCH (e)-[r]-(n:KG) " +
                "WHERE r.auditStatus=1 AND n.active RETURN " + ENTITY + ",collect(" + REL + ")",
                Collections.<String,Object>singletonMap("key","E"+id));
    }

    public JsonNode graph(String sp, String en, String key, boolean shared) {
        Map<String,Object> p = new HashMap<>();
        p.put("sp",sp); p.put("en",en); p.put("key",key);
        String query;
        if (shared) {
            // 两跳查询：物种 → 生境 ← 其他物种。
            query = "MATCH (a:KG:Species)-[x:HABITAT_IN|DISTRIBUTED_IN]->(h:KG:Habitat)" +
                    "<-[y:HABITAT_IN|DISTRIBUTED_IN]-(other:KG:Species) WHERE a<>other AND a.active " +
                    "AND h.active AND other.active AND x.auditStatus=1 AND y.auditStatus=1 AND " + SPECIES +
                    " UNWIND [x,y] AS r WITH startNode(r) AS a,r,endNode(r) AS b";
        } else if (!sp.isEmpty() && !en.isEmpty()) {
            query = "MATCH (a:KG:Species)-[r]-(b:KG:Entity) WHERE a.active AND b.active AND r.auditStatus=1 AND "
                    + SPECIES + " AND " + ENTITY_MATCH;
        } else if (sp.isEmpty() && en.isEmpty() && key.isEmpty()) {
            // 总览包含公开观察等没有 relationId 的关系，分类树仅在物种图鉴中显示。
            query = "MATCH (a:KG)-[r]->(b:KG) WHERE r.auditStatus=1 AND a.active AND b.active " +
                    "AND NOT a:Taxon AND NOT b:Taxon";
        } else {
            String focus = !key.isEmpty() ? "MATCH (a:KG {key:$key}) WHERE a.active AND NOT a:Taxon"
                    : !sp.isEmpty() ? "MATCH (a:KG:Species) WHERE a.active AND " + SPECIES
                    : "MATCH (b:KG:Entity) WHERE b.active AND " + ENTITY_MATCH + " WITH b AS a";
            query = focus + " OPTIONAL MATCH (a)-[r]-(b:KG) WHERE r.auditStatus=1 AND b.active AND NOT b:Taxon";
        }
        return db.query(query + PROJECT,p);
    }

    // Cypher 的关系类型仅来自固定映射，用户输入只作为参数保存。
    private String type(String label) {
        switch (label) {
            case "栖息于": return "HABITAT_IN";
            case "分布于": return "DISTRIBUTED_IN";
            case "行为": return "HAS_BEHAVIOR";
            case "取食": return "EATS";
            case "天敌": return "PREDATOR";
            case "食性": return "DIET";
            case "形态特征": return "MORPHOLOGY";
            default: return "RELATED";
        }
    }

    public KnowledgeRelation save(Map<String,Object> p, boolean editing) {
        // 先锁定序号节点，再检查重复和旧关系。整个替换操作在一个事务内完成。
        String q = "MATCH (m:KGMeta {key:'senzhi'}) SET m.version=coalesce(m.version,0)+1 WITH m " +
                "MATCH (a:KG {key:$a}),(b:KG {key:$b}) WHERE a.active AND b.active AND NOT EXISTS " +
                "{ MATCH (a)-[dup]->(b) WHERE dup.label=$label AND dup.relationId<>$id } ";
        q += editing
                ? "MATCH (:KG)-[old {relationId:$id,auditStatus:1}]->(:KG) WITH a,b,old,old.createdAt AS stamp,$id AS rid DELETE old "
                : "SET m.value=m.value+1 WITH a,b,m.value AS rid,$created AS stamp ";
        q += "CREATE (a)-[r:" + type((String)p.get("label")) + "]->(b) SET r.relationId=rid,r.createdAt=stamp," +
             "r.subjectId=$subjectId,r.subjectType=$subjectType,r.objectId=$objectId,r.objectType=$objectType," +
             "r.auditStatus=1,r.relationType=$relationType,r.label=$label,r.source=$source RETURN " + REL;
        JsonNode rows = db.query(q,p);
        return rows.size()==0 ? null : db.convert(rows.get(0).get(0),KnowledgeRelation.class);
    }

    public boolean delete(int id) {
        return db.query("MATCH (:KG)-[r {relationId:$id,auditStatus:1}]->(:KG) DELETE r RETURN count(*)",
                Collections.<String,Object>singletonMap("id",id)).get(0).get(0).asInt()>0;
    }
}
