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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 物种图鉴 + 生物分类树 + 收藏 */
@RestController
@RequestMapping("/api")
public class SpeciesController extends BaseController {

    @Autowired private BizSpeciesService speciesService;
    @Autowired private TaxonNodeService taxonService;
    @Autowired private BizFavoriteMapper favoriteMapper;

    // ========== 分类树 ==========
    @GetMapping("/taxon/children")
    public Result<List<TaxonNode>> taxonChildren(@RequestParam(required = false) Integer parentId,
                                                  @RequestParam(defaultValue = "PLANT") String category) {
        return Result.ok(taxonService.getChildren(parentId, category));
    }

    @GetMapping("/taxon/search")
    public Result<List<TaxonNode>> taxonSearch(@RequestParam String keyword) {
        return Result.ok(taxonService.search(keyword));
    }

    @GetMapping("/taxon/{taxonId}/path")
    public Result<String> taxonPath(@PathVariable Integer taxonId) {
        return Result.ok(taxonService.buildPathToRoot(taxonId));
    }

    @GetMapping("/taxon/{taxonId}")
    public Result<TaxonNode> taxonDetail(@PathVariable Integer taxonId) {
        TaxonNode node = taxonService.getById(taxonId);
        if (node == null) return Result.notFound();
        return Result.ok(node);
    }

    // ========== 物种 ==========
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
        try {
            favoriteMapper.insert(f);
        } catch (DuplicateKeyException duplicate) {
            return Result.badRequest("已收藏");
        }
        return Result.ok();
    }

    @DeleteMapping("/favorite/{speciesId}")
    public Result<?> unfavorite(@PathVariable Integer speciesId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        favoriteMapper.deleteByUserAndSpecies(user.getUserId(), speciesId);
        return Result.ok();
    }

    @GetMapping("/favorite/my")
    public Result<List<java.util.Map<String, Object>>> myFavorites(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(favoriteMapper.selectDetailByUserId(user.getUserId()));
    }
}
