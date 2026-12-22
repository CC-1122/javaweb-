package com.senzhi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.KnowledgeEntity;
import com.senzhi.entity.KnowledgeRelation;
import com.senzhi.repository.KnowledgeGraphRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class KnowledgeGraphService {
    @Autowired private KnowledgeGraphRepository repository;

    private String text(String s) {
        String value = s==null ? "" : s.trim();
        if (value.length()>128) throw new BusinessException(400,"查询条件过长");
        return value;
    }

    public List<KnowledgeEntity> entities(String type,String name) {
        return repository.entities(text(type),text(name));
    }

    public Map<String,Object> detail(int id) {
        JsonNode rows = repository.detail(id);
        if (rows.size()==0) throw new BusinessException(404,"知识实体不存在");
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("entity",rows.get(0).get(0));
        result.put("relations",rows.get(0).get(1));
        return result;
    }

    public Map<String,Object> graph(String species,String entity,String nodeKey,boolean shared) {
        String sp=text(species), en=text(entity), key=text(nodeKey);
        if (sp.matches("[Ss][0-9]+")) sp=sp.substring(1);
        if (en.matches("[Ee][0-9]+")) en=en.substring(1);
        if (!key.isEmpty() && (!key.matches("[TO][1-9][0-9]*") || !sp.isEmpty() || !en.isEmpty()))
            throw new BusinessException(400,"请单独指定分类或观察节点");
        if (shared && (sp.isEmpty() || !en.isEmpty()))
            throw new BusinessException(400,"同生境查询需要单独指定物种");
        Map<String,JsonNode> nodes = new LinkedHashMap<>();
        Set<JsonNode> edges = new LinkedHashSet<>();
        for (JsonNode row : repository.graph(sp,en,key,shared)) {
            for (int i : new int[]{0,2}) {
                JsonNode node = row.get(i);
                if (node!=null && !node.isNull()) nodes.put(node.get("id").asText(),node);
            }
            if (!row.get(1).isNull()) edges.add(row.get(1));
        }
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("nodes",nodes.values());
        result.put("edges",edges);
        return result;
    }

    private String key(String type,Integer id) {
        if (id==null || id<=0) throw new BusinessException(400,"节点编号必须是正整数");
        if ("SPECIES".equals(type)) return "S"+id;
        if ("ENTITY".equals(type)) return "E"+id;
        throw new BusinessException(400,"节点类型只能是 SPECIES 或 ENTITY");
    }

    public KnowledgeRelation save(Integer id, Integer subjectId,String subjectType,String relationType,
                                  Integer objectId,String objectType,String editor) {
        String a=key(subjectType,subjectId), b=key(objectType,objectId);
        if (a.equals(b)) throw new BusinessException(400,"请选择两个不同的节点");
        String type=text(relationType);
        if (!type.matches("[\\p{L}\\p{N}_ -]{1,64}")) throw new BusinessException(400,"请填写有效的关系名");
        String label=type;
        switch(type) {
            case "HABITAT_IN": label="栖息于"; break;
            case "DISTRIBUTED_IN": label="分布于"; break;
            case "BEHAVIOR": case "HAS_BEHAVIOR": label="行为"; break;
            case "EATS": label="取食"; break;
            default: break;
        }
        Map<String,Object> p=new HashMap<>();
        p.put("id",id==null ? -1 : id); p.put("a",a); p.put("b",b);
        p.put("subjectId",subjectId); p.put("subjectType",subjectType);
        p.put("objectId",objectId); p.put("objectType",objectType);
        p.put("relationType",type); p.put("label",label);
        p.put("created",LocalDateTime.now().withNano(0).toString());
        p.put("source","专家维护："+editor);
        KnowledgeRelation result=repository.save(p,id!=null);
        if (result==null) throw new BusinessException(409,"节点或原关系不存在，或关系已重复");
        return result;
    }

    public void delete(int id) {
        if (!repository.delete(id)) throw new BusinessException(404,"知识关系不存在");
    }
}
