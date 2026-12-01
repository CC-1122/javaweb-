package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.FieldSubArea;
import com.senzhi.entity.FieldWorkArea;
import com.senzhi.mapper.FieldSubAreaMapper;
import com.senzhi.mapper.FieldWorkAreaMapper;
import com.senzhi.service.AreaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** 作业区 + 分区 Service 实现 */
@Service
@Transactional
public class AreaServiceImpl implements AreaService {

    @Autowired private FieldWorkAreaMapper areaMapper;
    @Autowired private FieldSubAreaMapper subAreaMapper;

    @Override
    public FieldWorkArea create(FieldWorkArea area) {
        if (area.getName() == null || area.getName().trim().isEmpty()) {
            throw new BusinessException("作业区名称不能为空");
        }
        if (area.getBoundaryType() == null || area.getBoundaryType().isEmpty()) {
            area.setBoundaryType("POLYGON");
        }
        area.setVersionNo(1);
        area.setStatus(1);
        area.setDeletedFlag(0);
        area.setCreatedAt(LocalDateTime.now());
        area.setUpdatedAt(LocalDateTime.now());
        areaMapper.insert(area);
        return area;
    }

    @Override
    public PageInfo<FieldWorkArea> list(Integer orgId, String keyword, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<FieldWorkArea> list = areaMapper.selectList(orgId, keyword, 1);
        return new PageInfo<>(list);
    }

    @Override
    public FieldWorkArea getById(Integer areaId) {
        FieldWorkArea area = areaMapper.selectById(areaId);
        if (area == null) {
            throw new BusinessException("作业区不存在");
        }
        return area;
    }

    @Override
    public void update(FieldWorkArea area) {
        FieldWorkArea existing = areaMapper.selectById(area.getAreaId());
        if (existing == null) {
            throw new BusinessException("作业区不存在");
        }
        areaMapper.update(area);
    }

    @Override
    public void deactivate(Integer areaId) {
        FieldWorkArea area = areaMapper.selectById(areaId);
        if (area == null) {
            throw new BusinessException("作业区不存在");
        }
        areaMapper.logicDelete(areaId);
    }

    @Override
    public FieldSubArea addSubArea(FieldSubArea subArea) {
        FieldWorkArea area = areaMapper.selectById(subArea.getAreaId());
        if (area == null) {
            throw new BusinessException("作业区不存在");
        }
        if (subArea.getBoundaryJson() == null || subArea.getBoundaryJson().isEmpty()) {
            throw new BusinessException("分区边界数据不能为空");
        }
        subArea.setVersionNo(1);
        subArea.setStatus(1);
        subArea.setCreatedAt(LocalDateTime.now());
        subAreaMapper.insert(subArea);
        return subArea;
    }

    @Override
    public List<FieldSubArea> listSubAreas(Integer areaId) {
        return subAreaMapper.selectList(areaId, null, 1);
    }
}
