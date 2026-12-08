package com.senzhi.controller;

import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.BizSpecies;
import com.senzhi.entity.KnowledgeEntity;
import com.senzhi.entity.KnowledgeRelation;
import com.senzhi.entity.SysUser;
import com.senzhi.mapper.BizSpeciesMapper;
import com.senzhi.mapper.KnowledgeEntityMapper;
import com.senzhi.mapper.KnowledgeRelationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 知识图谱：实体 / 关系 / 图谱数据 */
@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController extends BaseController {

    @Autowired private KnowledgeEntityMapper entityMapper;
    @Autowired private KnowledgeRelationMapper relationMapper;
    @Autowired private BizSpeciesMapper speciesMapper;

    /** 实体列表（可按类型/名称筛选） */
    @GetMapping("/entities")
    public Result<List<KnowledgeEntity>> entities(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String name) {
        return Result.ok(entityMapper.selectList(entityType, name));
    }

    /** 实体详情 + 相关关系 */
    @GetMapping("/entity/{entityId}")
    public Result<Map<String, Object>> entity(@PathVariable Integer entityId) {
        KnowledgeEntity e = entityMapper.selectById(entityId);
        if (e == null) throw new BusinessException(404, "知识实体不存在");
        List<KnowledgeRelation> rels = relationMapper.selectList(null, null, null, 1);
        List<KnowledgeRelation> related = new ArrayList<KnowledgeRelation>();
        for (KnowledgeRelation r : rels) {
            if (entityId.equals(r.getObjectId()) || entityId.equals(r.getSubjectId())) {
                related.add(r);
            }
        }
        Map<String, Object> m = new HashMap<String, Object>();
        m.put("entity", e);
        m.put("relations", related);
        return Result.ok(m);
    }

    /**
     * 图谱数据（ECharts）：默认返回全部已审核关系；
     * 传 entityId 或 speciesId 时只返回该节点及其一跳邻居。
     */
    @GetMapping("/graph")
    public Result<Map<String, Object>> graph(
            @RequestParam(required = false) Integer speciesId,
            @RequestParam(required = false) Integer entityId) {
        List<KnowledgeRelation> all = relationMapper.selectList(null, null, null, 1);

        // 焦点节点（可选）
        String focus = null;
        if (speciesId != null) focus = "S" + speciesId;
        if (entityId != null) focus = "E" + entityId;

        Set<String> keep = new HashSet<String>();
        if (focus != null) {
            keep.add(focus);
            for (KnowledgeRelation r : all) {
                String s = "SPECIES".equals(r.getSubjectType()) ? "S" + r.getSubjectId() : "E" + r.getSubjectId();
                String o = "SPECIES".equals(r.getObjectType()) ? "S" + r.getObjectId() : "E" + r.getObjectId();
                if (focus.equals(s) || focus.equals(o)) { keep.add(s); keep.add(o); }
            }
        }

        Map<String, Map<String, Object>> nodes = new LinkedHashMap<String, Map<String, Object>>();
        List<Map<String, Object>> edges = new ArrayList<Map<String, Object>>();

        for (KnowledgeRelation r : all) {
            String sId = "SPECIES".equals(r.getSubjectType()) ? "S" + r.getSubjectId() : "E" + r.getSubjectId();
            String oId = "SPECIES".equals(r.getObjectType()) ? "S" + r.getObjectId() : "E" + r.getObjectId();
            if (focus != null && !(keep.contains(sId) && keep.contains(oId))) continue;

            addSpeciesNode(nodes, r.getSubjectType(), r.getSubjectId());
            addEntityNode(nodes, r.getSubjectType(), r.getSubjectId());
            addSpeciesNode(nodes, r.getObjectType(), r.getObjectId());
            addEntityNode(nodes, r.getObjectType(), r.getObjectId());

            Map<String, Object> edge = new HashMap<String, Object>();
            edge.put("source", sId);
            edge.put("target", oId);
            edge.put("label", relationLabel(r.getRelationType()));
            edges.add(edge);
        }

        Map<String, Object> data = new HashMap<String, Object>();
        data.put("nodes", new ArrayList<Map<String, Object>>(nodes.values()));
        data.put("edges", edges);
        return Result.ok(data);
    }

    /** 新增关系（专家/管理员） */
    @PostMapping("/relation")
    @RequireRole({"EXPERT", "ADMIN", "SUPER_ADMIN"})
    public Result<KnowledgeRelation> addRelation(
            @RequestParam Integer subjectId,
            @RequestParam String subjectType,
            @RequestParam String relationType,
            @RequestParam Integer objectId,
            @RequestParam String objectType,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        if (subjectId == null || objectId == null) {
            throw new BusinessException(400, "主体和客体不能为空");
        }
        if (!"SPECIES".equals(subjectType) && !"ENTITY".equals(subjectType)) {
            throw new BusinessException(400, "主体类型只能是 SPECIES 或 ENTITY");
        }
        if (!"SPECIES".equals(objectType) && !"ENTITY".equals(objectType)) {
            throw new BusinessException(400, "客体类型只能是 SPECIES 或 ENTITY");
        }
        KnowledgeRelation r = new KnowledgeRelation();
        r.setSubjectId(subjectId);
        r.setSubjectType(subjectType);
        r.setRelationType(relationType);
        r.setObjectId(objectId);
        r.setObjectType(objectType);
        r.setSource("专家维护：" + user.getRealName());
        r.setAuditStatus(1);
        r.setCreatedAt(LocalDateTime.now());
        relationMapper.insert(r);
        return Result.ok("关系已添加", r);
    }

    // ============== 内部工具 ==============

    private void addSpeciesNode(Map<String, Map<String, Object>> nodes,
                                String type, Integer id) {
        if (!"SPECIES".equals(type) || id == null) return;
        String key = "S" + id;
        if (nodes.containsKey(key)) return;
        BizSpecies sp = speciesMapper.selectById(id);
        Map<String, Object> node = new HashMap<String, Object>();
        node.put("id", key);
        node.put("name", sp != null ? sp.getCnName() : ("物种#" + id));
        node.put("category", "物种");
        node.put("type", "SPECIES");
        node.put("description", sp != null ? sp.getDescription() : "");
        nodes.put(key, node);
    }

    private void addEntityNode(Map<String, Map<String, Object>> nodes,
                               String type, Integer id) {
        if ("SPECIES".equals(type) || id == null) return;
        String key = "E" + id;
        if (nodes.containsKey(key)) return;
        KnowledgeEntity e = entityMapper.selectById(id);
        Map<String, Object> node = new HashMap<String, Object>();
        node.put("id", key);
        node.put("name", e != null ? e.getName() : ("实体#" + id));
        node.put("category", e != null ? typeLabel(e.getEntityType()) : "实体");
        node.put("type", "ENTITY");
        node.put("description", e != null ? e.getDescription() : "");
        nodes.put(key, node);
    }

    private String typeLabel(String entityType) {
        if ("HABITAT".equals(entityType)) return "生境";
        if ("BEHAVIOR".equals(entityType)) return "行为";
        if ("FOOD".equals(entityType)) return "食物";
        return "实体";
    }

    private String relationLabel(String relationType) {
        if ("HABITAT_IN".equals(relationType)) return "栖息于";
        if ("EATS".equals(relationType)) return "取食";
        if ("BEHAVIOR".equals(relationType)) return "行为";
        return relationType;
    }
}
