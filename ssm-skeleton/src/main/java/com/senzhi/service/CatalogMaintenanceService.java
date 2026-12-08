package com.senzhi.service;

import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.CatalogRevision;
import com.senzhi.entity.CatalogSpecies;
import com.senzhi.entity.TaxonNode;
import com.senzhi.mapper.BizSpeciesMapper;
import com.senzhi.mapper.CatalogMaintenanceMapper;
import com.senzhi.mapper.TaxonNodeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class CatalogMaintenanceService {
    private static final List<String> RANKS = Arrays.asList(
            "KINGDOM", "PHYLUM", "CLASS", "ORDER", "FAMILY", "GENUS", "SPECIES");

    private final CatalogMaintenanceMapper catalog;
    private final TaxonNodeMapper taxa;
    private final BizSpeciesMapper species;

    public CatalogMaintenanceService(CatalogMaintenanceMapper catalog, TaxonNodeMapper taxa,
                                     BizSpeciesMapper species) {
        this.catalog = catalog;
        this.taxa = taxa;
        this.species = species;
    }

    public List<TaxonNode> listTaxa() {
        return taxa.selectList(null, null, null, null);
    }

    public List<CatalogSpecies> listSpecies(String keyword) {
        return catalog.selectSpecies(text(keyword, 80, "搜索词", false));
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public int saveTaxon(Integer id, TaxonNode input) {
        Map<Integer, TaxonNode> tree = lockTree();
        TaxonNode existing = id == null ? null : requireTaxon(tree, id);
        TaxonNode node = new TaxonNode();
        node.setTaxonId(id);
        node.setParentId(input.getParentId());
        node.setCnName(text(input.getCnName(), 128, "中文名", true));
        node.setLatinName(text(input.getLatinName(), 128, "学名", false));
        node.setRank(input.getRank());
        node.setCategory(input.getCategory());
        node.setSource(text(input.getSource(), 255, "分类来源", true));
        node.setSortOrder(input.getSortOrder() == null ? 0 : input.getSortOrder());
        node.setHasSpecies(0);
        int rank = RANKS.indexOf(node.getRank());
        if (rank < 0 || !("ANIMAL".equals(node.getCategory()) || "PLANT".equals(node.getCategory()))) {
            throw new BusinessException("分类等级或动植物类别无效");
        }
        if (node.getSortOrder() < 0) throw new BusinessException("排序不能为负数");
        boolean structureChanged = existing == null || !Objects.equals(existing.getParentId(), node.getParentId())
                || !existing.getRank().equals(node.getRank()) || !existing.getCategory().equals(node.getCategory());
        validateParents(tree, node, rank, structureChanged);
        if (existing == null) {
            taxa.insert(node);
            return node.getTaxonId();
        }

        boolean rankOrCategoryChanged = !existing.getRank().equals(node.getRank())
                || !existing.getCategory().equals(node.getCategory());
        if ((rankOrCategoryChanged || node.getLatinName() == null) && catalog.countSpeciesAtTaxon(id) > 0) {
            if (rankOrCategoryChanged) throw new BusinessException(409, "已关联物种的分类不能修改等级或动植物类别");
            throw new BusinessException("已关联物种的分类必须保留学名");
        }
        if (rankOrCategoryChanged) {
            for (TaxonNode child : tree.values()) {
                if (id.equals(child.getParentId()) && (RANKS.indexOf(child.getRank()) != rank + 1
                        || !node.getCategory().equals(child.getCategory()))) {
                    throw new BusinessException(409, "修改会使现有子分类的等级或类别不匹配");
                }
            }
        }
        catalog.updateTaxon(node);
        if (!Objects.equals(existing.getCnName(), node.getCnName())
                || !Objects.equals(existing.getLatinName(), node.getLatinName())) {
            catalog.syncSpeciesNames(node);
        }
        return id;
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public void deleteTaxon(Integer id) {
        Map<Integer, TaxonNode> tree = lockTree();
        requireTaxon(tree, id);
        if (hasChildren(tree, id) || catalog.countSpeciesAtTaxon(id) > 0) {
            throw new BusinessException(409, "该分类仍有子节点或关联物种，不能删除");
        }
        taxa.deleteById(id);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public int saveSpecies(Integer id, CatalogSpecies input, Integer maintainerId) {
        Map<Integer, TaxonNode> tree = lockTree();
        TaxonNode leaf = requireTaxon(tree, input.getTaxonId());
        if (!"SPECIES".equals(leaf.getRank()) || hasChildren(tree, leaf.getTaxonId())) {
            throw new BusinessException("物种档案必须关联到种级叶节点");
        }
        CatalogSpecies current = id == null ? null : requireSpeciesVersion(id, input.getCatalogVersion());
        if ((current == null || !current.getTaxonId().equals(leaf.getTaxonId()))
                && catalog.countSpeciesAtTaxon(leaf.getTaxonId()) > 0) {
            throw new BusinessException(409, "该分类节点已有物种档案（包括已停用档案）");
        }
        CatalogSpecies updated = new CatalogSpecies();
        updated.setSpeciesId(id);
        updated.setTaxonId(leaf.getTaxonId());
        updated.setCnName(leaf.getCnName());
        updated.setLatinName(text(leaf.getLatinName(), 128, "种级节点学名", true));
        updated.setCategory(leaf.getCategory());
        updated.setHabitat(text(input.getHabitat(), 500, "生境", false));
        updated.setMorphology(text(input.getMorphology(), 5000, "形态特征", false));
        updated.setDescription(text(input.getDescription(), 5000, "简介", false));
        updated.setProtection(text(input.getProtection(), 64, "保护等级", false));
        updated.setSource(text(input.getSource(), 255, "档案来源", true));
        updated.setAuditStatus(1);
        updated.setMaintainerId(maintainerId);
        updated.setCatalogVersion(input.getCatalogVersion());
        if (current == null) {
            species.insert(updated);
        } else {
            requireChanged(catalog.updateSpecies(updated));
            if (!current.getTaxonId().equals(leaf.getTaxonId())) {
                catalog.setHasSpecies(current.getTaxonId(), 0);
            }
        }
        catalog.setHasSpecies(leaf.getTaxonId(), 1);
        return updated.getSpeciesId();
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public void archiveSpecies(Integer id, Integer version) {
        // Use the same lock order as catalogue updates before changing the leaf flag.
        catalog.lockTaxonomy();
        CatalogSpecies current = requireSpeciesVersion(id, version);
        requireChanged(catalog.archiveSpecies(id, version));
        catalog.setHasSpecies(current.getTaxonId(), 0);
    }

    public List<CatalogRevision> listRevisions(Integer proposerId, String status) {
        String filter = text(status, 16, "修订状态", false);
        if (filter != null && !Arrays.asList("PENDING", "APPROVED", "REJECTED").contains(filter)) {
            throw new BusinessException("修订状态无效");
        }
        return catalog.selectRevisions(proposerId, filter);
    }

    @Transactional
    public int submitRevision(CatalogRevision input, Integer proposerId) {
        CatalogSpecies current = requireSpeciesVersion(input.getSpeciesId(), input.getBaseVersion());
        if (!Integer.valueOf(1).equals(current.getAuditStatus())) {
            throw new BusinessException(404, "物种档案未公开");
        }
        CatalogRevision revision = new CatalogRevision();
        revision.setSpeciesId(current.getSpeciesId());
        revision.setBaseVersion(current.getCatalogVersion());
        revision.setProposerId(proposerId);
        revision.setHabitat(text(input.getHabitat(), 500, "生境", false));
        revision.setMorphology(text(input.getMorphology(), 5000, "形态特征", false));
        revision.setDescription(text(input.getDescription(), 5000, "简介", false));
        revision.setProtection(text(input.getProtection(), 64, "保护等级", false));
        revision.setSource(text(input.getSource(), 255, "修订来源", true));
        if (revision.getHabitat() == null && revision.getMorphology() == null
                && revision.getDescription() == null && revision.getProtection() == null) {
            throw new BusinessException("至少填写一项修订内容");
        }
        catalog.insertRevision(revision);
        return revision.getRevisionId();
    }

    @Transactional
    public void reviewRevision(Integer revisionId, boolean approve, String note, Integer reviewerId) {
        CatalogRevision revision = catalog.selectRevisionForUpdate(revisionId);
        if (revision == null) throw new BusinessException(404, "修订建议不存在");
        if (!"PENDING".equals(revision.getStatus())) throw new BusinessException(409, "该建议已处理");
        if (reviewerId.equals(revision.getProposerId())) throw new BusinessException(403, "不能审核自己的建议");
        revision.setReviewerId(reviewerId);
        revision.setDecisionNote(text(note, 500, "审核意见", !approve));
        revision.setStatus(approve ? "APPROVED" : "REJECTED");
        if (approve) requireChanged(catalog.applyRevision(revision));
        requireChanged(catalog.recordDecision(revision));
    }

    private Map<Integer, TaxonNode> lockTree() {
        Map<Integer, TaxonNode> tree = new HashMap<>();
        for (TaxonNode node : catalog.lockTaxonomy()) tree.put(node.getTaxonId(), node);
        return tree;
    }

    private static TaxonNode requireTaxon(Map<Integer, TaxonNode> tree, Integer id) {
        TaxonNode node = tree.get(id);
        if (node == null) throw new BusinessException(404, "分类节点不存在");
        return node;
    }

    private static boolean hasChildren(Map<Integer, TaxonNode> tree, Integer id) {
        for (TaxonNode node : tree.values()) {
            if (id.equals(node.getParentId())) return true;
        }
        return false;
    }

    private static void validateParents(Map<Integer, TaxonNode> tree, TaxonNode node, int rank,
                                        boolean structureChanged) {
        Integer parentId = node.getParentId();
        if ((rank == 0) != (parentId == null)) {
            throw new BusinessException("只有界级节点可以没有父节点");
        }
        Set<Integer> visited = new HashSet<>();
        if (node.getTaxonId() != null) visited.add(node.getTaxonId());
        int childRank = rank;
        boolean direct = true;
        while (parentId != null) {
            if (!visited.add(parentId)) throw new BusinessException("移动会造成分类循环");
            TaxonNode parent = tree.get(parentId);
            if (parent == null) throw new BusinessException("父分类不存在");
            int parentRank = RANKS.indexOf(parent.getRank());
            if (!node.getCategory().equals(parent.getCategory()) || parentRank < 0 || parentRank >= childRank
                    || (direct && structureChanged && parentRank != childRank - 1)) {
                throw new BusinessException("父分类必须属于同一动植物类别且等级正确");
            }
            if ((parentRank == 0) != (parent.getParentId() == null)) {
                throw new BusinessException("父分类的祖先路径不完整");
            }
            childRank = parentRank;
            parentId = parent.getParentId();
            direct = false;
        }
    }

    private CatalogSpecies requireSpeciesVersion(Integer speciesId, Integer version) {
        if (speciesId == null || version == null || version < 1) {
            throw new BusinessException("缺少物种编号或档案版本");
        }
        CatalogSpecies current = catalog.selectSpeciesForUpdate(speciesId);
        if (current == null) throw new BusinessException(404, "物种档案不存在或已停用");
        if (!version.equals(current.getCatalogVersion())) {
            throw new BusinessException(409, "档案已变更，请刷新后再操作");
        }
        return current;
    }

    private static void requireChanged(int rows) {
        if (rows != 1) throw new BusinessException(409, "档案已变更或停用，请刷新后再操作");
    }

    private static String text(String value, int max, String label, boolean required) {
        String clean = value == null ? "" : value.trim();
        if (clean.isEmpty()) {
            if (required) throw new BusinessException(label + "不能为空");
            return null;
        }
        if (clean.length() > max) throw new BusinessException(label + "不能超过 " + max + " 个字符");
        return clean;
    }
}
