package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.BizSpecies;
import com.senzhi.mapper.BizSpeciesMapper;
import com.senzhi.service.BizSpeciesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BizSpeciesServiceImpl implements BizSpeciesService {

    @Autowired private BizSpeciesMapper speciesMapper;

    @Override
    public BizSpecies getById(Integer speciesId) {
        return speciesMapper.selectById(speciesId);
    }

    @Override
    public PageInfo<BizSpecies> list(String keyword, String category, Integer taxonId, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<BizSpecies> list = speciesMapper.selectList(taxonId, category, keyword, null);
        return new PageInfo<>(list);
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
