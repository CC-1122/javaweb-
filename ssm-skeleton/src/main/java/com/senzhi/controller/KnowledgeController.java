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

/**
 * 知识图谱控制器 —— 维护“实体—关系”知识图谱，并输出 ECharts 可直接渲染的节点/边数据。
 * <p>调用链：知识图谱页面、物种详情页 → 本类 → KnowledgeEntityMapper / KnowledgeRelationMapper / BizSpeciesMapper
 * → knowledge_entity、knowledge_relation、biz_species 表。</p>
 * <p>权限：查询类接口（entities、entity、graph）完全开放，游客也能看图谱；
 * 新增关系接口标注 @RequireRole({"EXPERT", "ADMIN", "SUPER_ADMIN"})，只有专家和管理员能维护图谱数据。</p>
 * <p>作者：森知团队</p>
 */
/** 知识图谱：实体 / 关系 / 图谱数据 */
@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController extends BaseController {

    @Autowired private KnowledgeEntityMapper entityMapper;
    @Autowired private KnowledgeRelationMapper relationMapper;
    @Autowired private BizSpeciesMapper speciesMapper;

    /**
     * GET /api/knowledge/entities 查询知识实体列表（生境、行为、食物等）。
     * @param entityType 实体类型，可选（HABITAT/BEHAVIOR/FOOD）
     * @param name 实体名称关键字，可选，模糊匹配
     * @return Result.data 为 List&lt;KnowledgeEntity&gt;，元素含实体 ID、名称、类型、描述等
     */
    /** 实体列表（可按类型/名称筛选） */
    @GetMapping("/entities")
    public Result<List<KnowledgeEntity>> entities(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String name) {
        return Result.ok(entityMapper.selectList(entityType, name));
    }

    /**
     * GET /api/knowledge/entity/{entityId} 查看某个知识实体详情及其相关的全部关系。
     * @param entityId 实体 ID（路径参数）
     * @return Result.data 为 Map：entity（KnowledgeEntity）、relations（List&lt;KnowledgeRelation&gt;，含该实体作为主体或客体的所有关系）
     * @throws BusinessException 404 知识实体不存在
     */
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
     * GET /api/knowledge/graph 输出图谱渲染数据（节点 + 边）。
     * @param speciesId 物种 ID，可选；传了就只返回该物种这一节点及其一跳邻居
     * @param entityId 知识实体 ID，可选；传了就只返回该实体这一节点及其一跳邻居（与 speciesId 同时传时以 entityId 为准）
     * @return Result.data 为 Map：nodes（节点列表，每项含 id、name、category、type、description）、
     *         edges（边列表，每项含 source、target、label（关系中文名））
     */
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

    /**
     * POST /api/knowledge/relation 新增一条知识关系（如“某物种—栖息于—某生境”），新增即视为已审核。
     * @param subjectId 主体 ID，必填（根据 subjectType 解释为物种 ID 或实体 ID）
     * @param subjectType 主体类型，必填，只能是 SPECIES 或 ENTITY
     * @param relationType 关系类型，必填（如 HABITAT_IN 栖息于、EATS 取食、BEHAVIOR 行为）
     * @param objectId 客体 ID，必填（同样按 objectType 解释）
     * @param objectType 客体类型，必填，只能是 SPECIES 或 ENTITY
     * @param req 当前请求，用于从 Session 取登录用户（关系来源会记为“专家维护：姓名”）
     * @return Result.data 为新建的 KnowledgeRelation
     * @throws BusinessException 400 主体/客体为空或类型非法
     */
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

    /** 私有辅助：把一个物种节点放进图谱节点表（key 前缀 S），已存在则跳过。 */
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

    /** 私有辅助：把一个知识实体节点放进图谱节点表（key 前缀 E），已存在则跳过。 */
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

    /** 私有辅助：把实体类型码翻译成节点分组中文名（生境/行为/食物/实体）。 */
    private String typeLabel(String entityType) {
        if ("HABITAT".equals(entityType)) return "生境";
        if ("BEHAVIOR".equals(entityType)) return "行为";
        if ("FOOD".equals(entityType)) return "食物";
        return "实体";
    }

    /** 私有辅助：把关系类型码翻译成连线上的中文标签（栖息于/取食/行为）。 */
    private String relationLabel(String relationType) {
        if ("HABITAT_IN".equals(relationType)) return "栖息于";
        if ("EATS".equals(relationType)) return "取食";
        if ("BEHAVIOR".equals(relationType)) return "行为";
        return relationType;
    }
}
