package com.senzhi.controller;

import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.KnowledgeEntity;
import com.senzhi.entity.KnowledgeRelation;
import com.senzhi.service.KnowledgeGraphService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/** 保持图谱、问答和物种页的原接口。业务判断由 Service 完成，图查询由 Neo4j 执行。 */
@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController extends BaseController {
    @Autowired private KnowledgeGraphService service;

    @GetMapping("/entities")
    public Result<List<KnowledgeEntity>> entities(@RequestParam(required=false) String entityType,
                                                  @RequestParam(required=false) String name) {
        return Result.ok(service.entities(entityType,name));
    }

    @GetMapping("/entity/{entityId}")
    public Result<Map<String,Object>> entity(@PathVariable Integer entityId) {
        return Result.ok(service.detail(entityId));
    }

    /** 兼容原 ID 链接，也允许直接输入中文名称或学名。 */
    @GetMapping("/graph")
    public Result<Map<String,Object>> graph(@RequestParam(required=false) String speciesId,
            @RequestParam(required=false) String entityId, @RequestParam(required=false) String nodeKey,
            @RequestParam(defaultValue="false") boolean sharedHabitat) {
        return Result.ok(service.graph(speciesId,entityId,nodeKey,sharedHabitat));
    }

    @PostMapping("/relation")
    @RequireRole({"EXPERT","ADMIN","SUPER_ADMIN"})
    public Result<KnowledgeRelation> addRelation(@RequestParam Integer subjectId,
            @RequestParam String subjectType, @RequestParam String relationType,
            @RequestParam Integer objectId, @RequestParam String objectType, HttpServletRequest req) {
        return Result.ok("关系已添加",service.save(null,subjectId,subjectType,relationType,objectId,objectType,
                SessionUtil.requireUser(req).getRealName()));
    }

    @PutMapping("/relation/{id}")
    @RequireRole({"EXPERT","ADMIN","SUPER_ADMIN"})
    public Result<KnowledgeRelation> edit(@PathVariable Integer id,@RequestBody KnowledgeRelation r,
                                          HttpServletRequest req) {
        return Result.ok("关系已更新",service.save(id,r.getSubjectId(),r.getSubjectType(),r.getRelationType(),
                r.getObjectId(),r.getObjectType(),SessionUtil.requireUser(req).getRealName()));
    }

    @DeleteMapping("/relation/{id}")
    @RequireRole({"EXPERT","ADMIN","SUPER_ADMIN"})
    public Result<Void> delete(@PathVariable Integer id,HttpServletRequest req) {
        SessionUtil.requireUser(req);
        service.delete(id);
        return Result.ok();
    }
}
