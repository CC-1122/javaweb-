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

@Service
public class BizSpeciesServiceImpl implements BizSpeciesService {

    @Autowired private BizSpeciesMapper speciesMapper;
    @Autowired private TaxonNodeService taxonService;

    @Override
    public BizSpecies getById(Integer speciesId) {
        return speciesMapper.selectById(speciesId);
    }

    @Override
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
    public List<BizSpecies> listByTaxonId(Integer taxonId) {
        return speciesMapper.selectList(taxonId, null, null, null);
    }

    @Override
    @Transactional
    public boolean create(BizSpecies species) {
        species.setAuditStatus(1);
        species.setDeletedFlag(0);
        species.setCreatedAt(LocalDateTime.now());
        return speciesMapper.insert(species) > 0;
    }

    @Override
    public boolean update(BizSpecies species) {
        species.setUpdatedAt(LocalDateTime.now());
        return speciesMapper.update(species) > 0;
    }

    @Override
    public boolean delete(Integer speciesId) {
        BizSpecies s = speciesMapper.selectById(speciesId);
        if (s == null) throw new BusinessException("物种不存在");
        // 检查是否有关联样本/观察
        return speciesMapper.logicDelete(speciesId) > 0;
    }
}
