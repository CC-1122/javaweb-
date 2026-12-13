package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.BizSpecies;
import com.senzhi.mapper.BizSpeciesMapper;
import com.senzhi.service.BizSpeciesService;
import com.senzhi.service.TaxonNodeService;
import com.senzhi.entity.TaxonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * BizSpeciesServiceImpl 业务实现 —— 物种名录的查询、维护，以及按分类树递归检索物种。
 * <p>调用方：SpeciesController；依赖：BizSpeciesMapper、TaxonNodeService。</p>
 * <p>关键规则：列表只查未删除（deletedFlag=0）的物种；create 强制 auditStatus=1；delete 为逻辑删除，保留历史样本引用。</p>
 * <p>作者：森知团队</p>
 */
@Service
public class BizSpeciesServiceImpl implements BizSpeciesService {

    @Autowired private BizSpeciesMapper speciesMapper;
    @Autowired private TaxonNodeService taxonService;

    @Override
    // 简单委托：直接按主键查物种，查不到返回 null。
    public BizSpecies getById(Integer speciesId) {
        return speciesMapper.selectById(speciesId);
    }

    @Override
    // 关键步骤：1. 纠正分页参数；2. 关键字去空格并限长 80；3. 把分类节点展开为"本节点 + 所有子孙节点"；4. PageHelper 分页查询未删除物种。
    public PageInfo<BizSpecies> list(String keyword, String category, Integer taxonId, int pageNum, int pageSize) {
        if (pageNum <= 0) pageNum = 1;
        if (pageSize <= 0 || pageSize > 50) pageSize = 12;
        String cleanKeyword = keyword == null ? null : keyword.trim();
        if (cleanKeyword != null && cleanKeyword.length() > 80) {
            throw new BusinessException("搜索关键词不能超过 80 个字符");
        }
        List<Integer> taxonIds = collectTaxonIds(taxonId);
        PageHelper.startPage(pageNum, pageSize);
        List<BizSpecies> list = speciesMapper.selectCatalog(taxonIds, category, cleanKeyword, 1);
        return new PageInfo<>(list);
    }

    // 分类节点向下展开：用队列 + 已访问集合做广度遍历，避免环形父子关系死循环；节点数超 1000 视为分类树异常。
    private List<Integer> collectTaxonIds(Integer rootId) {
        if (rootId == null) return null;
        Set<Integer> visited = new LinkedHashSet<Integer>();
        List<Integer> queue = new ArrayList<Integer>();
        queue.add(rootId);
        for (int i = 0; i < queue.size(); i++) {
            Integer current = queue.get(i);
            if (!visited.add(current)) continue;
            List<TaxonNode> children = taxonService.getChildren(current, null);
            for (TaxonNode child : children) {
                if (!visited.contains(child.getTaxonId())) queue.add(child.getTaxonId());
            }
            if (visited.size() > 1000) throw new BusinessException("分类节点数量异常");
        }
        return new ArrayList<Integer>(visited);
    }

    @Override
    // 简单委托：按分类节点查物种，查询条件只用到 taxonId。
    public List<BizSpecies> listByTaxonId(Integer taxonId) {
        return speciesMapper.selectList(taxonId, null, null, null);
    }

    @Override
    @Transactional
    // 关键步骤：1. 强制审核状态为 1（名录数据由管理端录入，无需再走审核）；2. 补删除标记与创建时间；3. 插入并返回是否成功。
    public boolean create(BizSpecies species) {
        species.setAuditStatus(1);
        species.setDeletedFlag(0);
        species.setCreatedAt(LocalDateTime.now());
        return speciesMapper.insert(species) > 0;
    }

    @Override
    // 关键步骤：刷新 updatedAt 后整体更新，返回是否影响至少一行。
    public boolean update(BizSpecies species) {
        species.setUpdatedAt(LocalDateTime.now());
        return speciesMapper.update(species) > 0;
    }

    @Override
    // 关键步骤：1. 查物种确认存在（不存在抛"物种不存在"）；2. 走 logicDelete 只置删除标记，保留历史样本对它的引用。
    public boolean delete(Integer speciesId) {
        BizSpecies s = speciesMapper.selectById(speciesId);
        if (s == null) throw new BusinessException("物种不存在");
        // 检查是否有关联样本/观察
        return speciesMapper.logicDelete(speciesId) > 0;
    }
}
