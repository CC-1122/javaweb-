package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.PageResult;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.BizFavorite;
import com.senzhi.entity.BizSpecies;
import com.senzhi.entity.SysUser;
import com.senzhi.entity.TaxonNode;
import com.senzhi.mapper.BizFavoriteMapper;
import com.senzhi.service.BizSpeciesService;
import com.senzhi.service.TaxonNodeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 物种图鉴控制器 —— 提供生物分类树浏览、物种检索与详情、以及“我的收藏”相关接口。
 * <p>调用链：物种图鉴/识图结果页 → 本类 → BizSpeciesService / TaxonNodeService / BizFavoriteMapper → biz_species、taxon_node、biz_favorite 表。</p>
 * <p>权限：所有查询接口（taxon*、species/list、species/{id}）完全开放，游客也能浏览（未登录时详情里不带 favorited 字段）；
 * 收藏相关接口（/favorite 系列）在方法内用 SessionUtil.requireUser(req) 要求登录，游客不可用。本类没有 @RequireRole 限制。</p>
 * <p>作者：森知团队</p>
 */
/** 物种图鉴 + 生物分类树 + 收藏 */
@RestController
@RequestMapping("/api")
public class SpeciesController extends BaseController {

    @Autowired private BizSpeciesService speciesService;
    @Autowired private TaxonNodeService taxonService;
    @Autowired private BizFavoriteMapper favoriteMapper;

    // ========== 分类树 ==========
    /**
     * GET /api/taxon/children 查询分类树某一层的子节点，用于逐级展开（界→门→纲…）。
     * @param parentId 父节点 ID，可选；不传则取根节点下的第一层
     * @param category 物种大类，默认 PLANT（植物），也可传 ANIMAL（动物）
     * @return Result.data 为 List&lt;TaxonNode&gt;，元素含分类节点 ID、名称、层级等
     */
    @GetMapping("/taxon/children")
    public Result<List<TaxonNode>> taxonChildren(@RequestParam(required = false) Integer parentId,
                                                  @RequestParam(defaultValue = "PLANT") String category) {
        return Result.ok(taxonService.getChildren(parentId, category));
    }

    /**
     * GET /api/taxon/search 按关键字搜索分类节点（分类名模糊匹配）。
     * @param keyword 搜索关键字，必填
     * @return Result.data 为 List&lt;TaxonNode&gt; 匹配到的分类节点列表
     */
    @GetMapping("/taxon/search")
    public Result<List<TaxonNode>> taxonSearch(@RequestParam String keyword) {
        return Result.ok(taxonService.search(keyword));
    }

    /**
     * GET /api/taxon/{taxonId}/path 取某个分类节点到根的完整路径文字（如“植物界 &gt; 被子植物门 &gt; …”）。
     * @param taxonId 分类节点 ID（路径参数）
     * @return Result.data 为拼接好的路径字符串
     */
    @GetMapping("/taxon/{taxonId}/path")
    public Result<String> taxonPath(@PathVariable Integer taxonId) {
        return Result.ok(taxonService.buildPathToRoot(taxonId));
    }

    /**
     * GET /api/taxon/{taxonId} 查询单个分类节点详情。
     * @param taxonId 分类节点 ID（路径参数）
     * @return Result.data 为 TaxonNode；节点不存在时返回 404 空结果
     */
    @GetMapping("/taxon/{taxonId}")
    public Result<TaxonNode> taxonDetail(@PathVariable Integer taxonId) {
        TaxonNode node = taxonService.getById(taxonId);
        if (node == null) return Result.notFound();
        return Result.ok(node);
    }

    // ========== 物种 ==========
    /**
     * GET /api/species/list 分页查询物种（图鉴列表页）。
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param keyword 物种名称/学名关键字，可选
     * @param category 物种大类（PLANT/ANIMAL），可选
     * @param taxonId 分类节点 ID，可选，只看该分类下的物种
     * @return Result.data 为 PageResult，字段 total、pageNum、pageSize、pages 和 list（list 是 BizSpecies 列表：中文名、学名、分类、封面图等）
     */
    @GetMapping("/species/list")
    public Result<PageResult<BizSpecies>> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer taxonId) {
        PageInfo<BizSpecies> info = speciesService.list(keyword, category, taxonId, pageNum, pageSize);
        PageResult<BizSpecies> pr = new PageResult<>(info.getTotal(), info.getPageNum(), info.getPageSize(), info.getPages(), info.getList());
        return Result.ok(pr);
    }

    /**
     * GET /api/species/{speciesId} 物种详情页数据（物种本体 + 分类节点 + 分类路径 + 是否已收藏）。
     * @param speciesId 物种 ID（路径参数）
     * @param req 当前请求，用于取登录用户；已登录才返回 favorited 字段，游客不返回
     * @return Result.data 为 Map：species（BizSpecies 对象）、taxonNode（所属分类节点）、taxonPath（到根的路径）、
     *         favorited（Boolean，仅登录用户有）；物种不存在或未通过审核时返回 404 空结果
     */
    @GetMapping("/species/{speciesId}")
    public Result<Map<String, Object>> detail(@PathVariable Integer speciesId, HttpServletRequest req) {
        BizSpecies sp = speciesService.getById(speciesId);
        if (sp == null || sp.getAuditStatus() == null || sp.getAuditStatus() != 1) return Result.notFound();

        TaxonNode tn = taxonService.getById(sp.getTaxonId());
        String path = taxonService.buildPathToRoot(sp.getTaxonId());

        Map<String, Object> m = new HashMap<>();
        m.put("species", sp);
        m.put("taxonNode", tn);
        m.put("taxonPath", path);

        SysUser user = SessionUtil.getUser(req);
        if (user != null) {
            m.put("favorited", favoriteMapper.exists(user.getUserId(), speciesId));
        }
        return Result.ok(m);
    }

    // ========== 收藏 ==========
    /**
     * POST /api/favorite 收藏一个物种。
     * @param speciesId 物种 ID（表单/查询参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为空；物种不存在或未过审返回 404，重复收藏返回 400“已收藏”
     */
    @PostMapping("/favorite")
    public Result<?> favorite(@RequestParam Integer speciesId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        BizSpecies species = speciesService.getById(speciesId);
        if (species == null || species.getAuditStatus() == null || species.getAuditStatus() != 1) {
            return Result.notFound();
        }
        if (favoriteMapper.exists(user.getUserId(), speciesId)) {
            return Result.badRequest("已收藏");
        }
        BizFavorite f = new BizFavorite();
        f.setUserId(user.getUserId());
        f.setSpeciesId(speciesId);
        favoriteMapper.insert(f);
        return Result.ok();
    }

    /**
     * DELETE /api/favorite/{speciesId} 取消收藏。
     * @param speciesId 物种 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为空，仅表示操作成功（没收藏过也按成功返回）
     */
    @DeleteMapping("/favorite/{speciesId}")
    public Result<?> unfavorite(@PathVariable Integer speciesId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        int rows = favoriteMapper.deleteByUserAndSpecies(user.getUserId(), speciesId);
        if (rows == 0) {
            return Result.badRequest("该物种尚未收藏或已取消收藏");
        }
        return Result.ok();
    }

    /**
     * GET /api/favorite/my 我收藏的物种列表。
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为列表，每项是收藏记录关联的物种信息（Map 形式，含物种 ID、名称、图片等）
     */
    @GetMapping("/favorite/my")
    public Result<List<java.util.Map<String, Object>>> myFavorites(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(favoriteMapper.selectDetailByUserId(user.getUserId()));
    }
}
