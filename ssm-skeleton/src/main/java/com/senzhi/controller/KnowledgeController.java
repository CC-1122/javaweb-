package com.senzhi.controller;

import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.BizSpecies;
import com.senzhi.entity.KnowledgeEntity;
import com.senzhi.entity.KnowledgeObservation;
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

    private static final String SPECIES = "SPECIES";
    private static final String ENTITY = "ENTITY";
    private static final String OBSERVATION = "OBSERVATION";
    private static final String OBSERVATION_SOURCE = "公开且审核通过的观察记录";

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
        if (entityId <= 0) throw new BusinessException(404, "知识实体不存在");
        KnowledgeEntity e = entityMapper.selectById(entityId);
        if (e == null) throw new BusinessException(404, "知识实体不存在");
        List<KnowledgeRelation> related = relationMapper.selectPublicGraphRelations(entityId);
        for (KnowledgeRelation relation : related) {
            relation.setSource(publicSource(relation.getSource()));
        }
        Map<String, Object> m = new HashMap<String, Object>();
        m.put("entity", e);
        m.put("relations", related);
        return Result.ok(m);
    }

    @GetMapping("/observation/{observationId}")
    public Result<KnowledgeObservation> observation(@PathVariable Integer observationId) {
        if (observationId <= 0) throw new BusinessException(404, "公开观察记录不存在");
        List<KnowledgeObservation> observations = relationMapper.selectPublicGraphObservations(null, observationId);
        if (observations.isEmpty()) throw new BusinessException(404, "公开观察记录不存在");
        return Result.ok(observations.get(0));
    }

    /**
     * 无参数时显示公开关系与最近公开观察。传入物种或实体编号时显示其一跳邻居。
     */
    @GetMapping("/graph")
    public Result<Map<String, Object>> graph(
            @RequestParam(required = false) Integer speciesId,
            @RequestParam(required = false) Integer entityId) {
        Map<String, Map<String, Object>> nodes = new LinkedHashMap<>();
        List<Map<String, Object>> edges = new ArrayList<>();
        Map<String, Map<String, Object>> nodeCache = new HashMap<>();
        String focus = entityId == null ? nodeKey(SPECIES, speciesId) : nodeKey(ENTITY, entityId);
        if (speciesId != null || entityId != null) {
            Map<String, Object> root = entityId == null
                    ? publicNode(SPECIES, speciesId, nodeCache) : publicNode(ENTITY, entityId, nodeCache);
            if (root == null) throw new BusinessException(404, "公开图谱节点不存在");
            nodes.put(focus, root);
        }
        List<KnowledgeRelation> relations = relationMapper.selectPublicGraphRelations(null);
        Set<String> keep = new HashSet<>();
        if (focus != null) {
            keep.add(focus);
            for (KnowledgeRelation relation : relations) {
                String subject = nodeKey(relation.getSubjectType(), relation.getSubjectId());
                String object = nodeKey(relation.getObjectType(), relation.getObjectId());
                if (subject != null && object != null && (focus.equals(subject) || focus.equals(object))) {
                    keep.add(subject);
                    keep.add(object);
                }
            }
        }

        for (KnowledgeRelation relation : relations) {
            String subject = nodeKey(relation.getSubjectType(), relation.getSubjectId());
            String object = nodeKey(relation.getObjectType(), relation.getObjectId());
            if (focus != null && !(keep.contains(subject) && keep.contains(object))) continue;
            Map<String, Object> subjectNode = publicNode(relation.getSubjectType(), relation.getSubjectId(), nodeCache);
            Map<String, Object> objectNode = publicNode(relation.getObjectType(), relation.getObjectId(), nodeCache);
            if (subjectNode == null || objectNode == null) continue;
            nodes.putIfAbsent(subject, subjectNode);
            nodes.putIfAbsent(object, objectNode);
            Map<String, Object> edge = graphEdge(subject, object, relationLabel(relation.getRelationType()),
                    publicSource(relation.getSource()));
            edge.put("relationId", relation.getRelationId());
            edges.add(edge);
        }

        // 观察节点通过物种关联，实体聚焦时只显示实体的一跳邻居。
        if (entityId == null) {
            for (KnowledgeObservation observation : relationMapper.selectPublicGraphObservations(speciesId, null)) {
                Map<String, Object> species = publicNode(SPECIES, observation.getSpeciesId(), nodeCache);
                if (species == null) continue;
                String subject = nodeKey(SPECIES, observation.getSpeciesId());
                String object = nodeKey(OBSERVATION, observation.getObservationId());
                if (object == null) continue;
                nodes.putIfAbsent(subject, species);
                nodes.put(object, graphNode(object, observation.getObservationId(), OBSERVATION, "观察记录",
                        observation.getObservationDate() + " · " + observation.getSpeciesName(),
                        "", OBSERVATION_SOURCE));
                edges.add(graphEdge(subject, object, "关联观察", OBSERVATION_SOURCE));
            }
        }

        Map<String, Object> data = new HashMap<>();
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
        if (!SPECIES.equals(subjectType) && !ENTITY.equals(subjectType)) {
            throw new BusinessException(400, "主体类型只能是 SPECIES 或 ENTITY");
        }
        if (!SPECIES.equals(objectType) && !ENTITY.equals(objectType)) {
            throw new BusinessException(400, "客体类型只能是 SPECIES 或 ENTITY");
        }
        String label = relationType == null ? "" : relationType.trim();
        if (label.isEmpty() || label.length() > 64) {
            throw new BusinessException(400, "关系类型须为 1 至 64 个字符");
        }
        Map<String, Map<String, Object>> nodes = new HashMap<>();
        if (publicNode(subjectType, subjectId, nodes) == null || publicNode(objectType, objectId, nodes) == null) {
            throw new BusinessException(400, "主体和客体须指向存在的实体或公开物种");
        }
        KnowledgeRelation r = new KnowledgeRelation();
        r.setSubjectId(subjectId);
        r.setSubjectType(subjectType);
        r.setRelationType(label);
        r.setObjectId(objectId);
        r.setObjectType(objectType);
        r.setSource("专家维护：" + user.getRealName());
        r.setAuditStatus(1);
        r.setCreatedAt(LocalDateTime.now());
        relationMapper.insert(r);
        return Result.ok("关系已添加", r);
    }

    // ============== 内部工具 ==============

    private String nodeKey(String type, Integer id) {
        if (id == null || id <= 0) return null;
        if (SPECIES.equals(type)) return "S" + id;
        if (ENTITY.equals(type)) return "E" + id;
        if (OBSERVATION.equals(type)) return "O" + id;
        return null;
    }

    private Map<String, Object> publicNode(String type, Integer id, Map<String, Map<String, Object>> cache) {
        String key = nodeKey(type, id);
        if (key == null) return null;
        if (cache.containsKey(key)) return cache.get(key);
        Map<String, Object> node = null;
        if (SPECIES.equals(type)) {
            BizSpecies species = speciesMapper.selectById(id);
            if (species != null && Integer.valueOf(1).equals(species.getAuditStatus())
                    && Integer.valueOf(0).equals(species.getDeletedFlag())) {
                node = graphNode(key, id, type, "物种", species.getCnName(),
                        species.getDescription(), species.getSource());
            }
        } else if (ENTITY.equals(type)) {
            KnowledgeEntity entity = entityMapper.selectById(id);
            if (entity != null) {
                node = graphNode(key, id, type, typeLabel(entity.getEntityType()), entity.getName(),
                        entity.getDescription(), entity.getSource());
            }
        }
        cache.put(key, node);
        return node;
    }

    private Map<String, Object> graphNode(String key, Integer refId, String type, String category,
                                          String name, String description, String provenance) {
        Map<String, Object> node = new HashMap<>();
        node.put("id", key);
        node.put("refId", refId);
        node.put("name", name);
        node.put("category", category);
        node.put("type", type);
        node.put("description", description == null ? "" : description);
        node.put("provenance", provenance);
        return node;
    }

    private Map<String, Object> graphEdge(String subject, String object, String label, String provenance) {
        Map<String, Object> edge = new HashMap<>();
        edge.put("source", subject);
        edge.put("target", object);
        edge.put("label", label);
        edge.put("provenance", provenance);
        return edge;
    }

    private String publicSource(String source) {
        String trimmed = source == null ? "" : source.trim();
        if (trimmed.isEmpty()) return "未注明";
        if (trimmed.startsWith("专家维护：")) return "专家维护";
        return trimmed;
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
