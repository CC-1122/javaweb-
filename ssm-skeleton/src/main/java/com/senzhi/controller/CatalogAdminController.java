package com.senzhi.controller;

import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.CatalogRevision;
import com.senzhi.entity.CatalogSpecies;
import com.senzhi.entity.SysRole;
import com.senzhi.entity.SysUser;
import com.senzhi.entity.TaxonNode;
import com.senzhi.service.CatalogMaintenanceService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@Controller
@RequireRole({"EXPERT", "ADMIN", "SUPER_ADMIN"})
public class CatalogAdminController {
    private final CatalogMaintenanceService catalog;

    public CatalogAdminController(CatalogMaintenanceService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/page/catalog/manage")
    public String page(HttpServletRequest request) {
        SysUser user = SessionUtil.getUser(request);
        if (user != null && user.getRoles() != null) {
            for (SysRole role : user.getRoles()) {
                String code = role.getRoleCode();
                if ("EXPERT".equals(code) || "ADMIN".equals(code) || "SUPER_ADMIN".equals(code)) {
                    return "admin/catalog";
                }
            }
        }
        return "error/403";
    }

    @GetMapping("/api/catalog-admin/species")
    @ResponseBody
    public Result<List<CatalogSpecies>> species(@RequestParam(required = false) String keyword) {
        return Result.ok(catalog.listSpecies(keyword));
    }

    @GetMapping("/api/catalog-admin/taxa")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    @ResponseBody
    public Result<List<TaxonNode>> taxa() {
        return Result.ok(catalog.listTaxa());
    }

    @PostMapping("/api/catalog-admin/taxa")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    @ResponseBody
    public Result<Integer> createTaxon(@RequestBody TaxonNode node) {
        return Result.ok(catalog.saveTaxon(null, node));
    }

    @PutMapping("/api/catalog-admin/taxa/{id}")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    @ResponseBody
    public Result<Integer> updateTaxon(@PathVariable Integer id, @RequestBody TaxonNode node) {
        return Result.ok(catalog.saveTaxon(id, node));
    }

    @DeleteMapping("/api/catalog-admin/taxa/{id}")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    @ResponseBody
    public Result<Void> deleteTaxon(@PathVariable Integer id) {
        catalog.deleteTaxon(id);
        return Result.ok();
    }

    @PostMapping("/api/catalog-admin/species")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    @ResponseBody
    public Result<Integer> createSpecies(@RequestBody CatalogSpecies species, HttpServletRequest request) {
        return Result.ok(catalog.saveSpecies(null, species, SessionUtil.requireUser(request).getUserId()));
    }

    @PutMapping("/api/catalog-admin/species/{id}")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    @ResponseBody
    public Result<Integer> updateSpecies(@PathVariable Integer id, @RequestBody CatalogSpecies species,
                                         HttpServletRequest request) {
        return Result.ok(catalog.saveSpecies(id, species, SessionUtil.requireUser(request).getUserId()));
    }

    @DeleteMapping("/api/catalog-admin/species/{id}")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    @ResponseBody
    public Result<Void> archiveSpecies(@PathVariable Integer id, @RequestParam Integer version) {
        catalog.archiveSpecies(id, version);
        return Result.ok();
    }

    @GetMapping("/api/catalog-admin/revisions/mine")
    @RequireRole({"EXPERT"})
    @ResponseBody
    public Result<List<CatalogRevision>> myRevisions(HttpServletRequest request) {
        return Result.ok(catalog.listRevisions(SessionUtil.requireUser(request).getUserId(), null));
    }

    @PostMapping("/api/catalog-admin/revisions")
    @RequireRole({"EXPERT"})
    @ResponseBody
    public Result<Integer> submitRevision(@RequestBody CatalogRevision revision, HttpServletRequest request) {
        return Result.ok(catalog.submitRevision(revision, SessionUtil.requireUser(request).getUserId()));
    }

    @GetMapping("/api/catalog-admin/revisions")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    @ResponseBody
    public Result<List<CatalogRevision>> revisions(@RequestParam(required = false) String status) {
        return Result.ok(catalog.listRevisions(null, status));
    }

    @PostMapping("/api/catalog-admin/revisions/{id}/review")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    @ResponseBody
    public Result<Void> review(@PathVariable Integer id, @RequestParam boolean approve,
                               @RequestParam(required = false) String note, HttpServletRequest request) {
        catalog.reviewRevision(id, approve, note, SessionUtil.requireUser(request).getUserId());
        return Result.ok();
    }
}
