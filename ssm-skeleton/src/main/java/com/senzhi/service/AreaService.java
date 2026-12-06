package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.entity.FieldSubArea;
import com.senzhi.entity.FieldWorkArea;

import java.util.List;

/** 作业区 + 分区 服务接口 */
public interface AreaService {

    /** 创建作业区（Controller 已设置 creatorId） */
    FieldWorkArea create(FieldWorkArea area, Integer userId);

    /** 分页查询作业区列表（支持 orgId + keyword） */
    PageInfo<FieldWorkArea> list(Integer orgId, String keyword, int pageNum, int pageSize);

    PageInfo<FieldWorkArea> listForUser(Integer orgId, String keyword, int pageNum, int pageSize, Integer userId);

    FieldWorkArea getForUser(Integer areaId, Integer userId);

    /** 查询作业区详情 */
    FieldWorkArea getById(Integer areaId);

    /** 更新作业区（Controller 已设置 areaId） */
    void update(FieldWorkArea area, Integer userId);

    /** 停用作业区（逻辑删除） */
    void deactivate(Integer areaId, Integer userId);

    /** 创建作业区分区（Controller 已设置 areaId） */
    FieldSubArea addSubArea(FieldSubArea subArea, Integer userId);

    /** 修改分区边界或名称，版本号自动递增 */
    void updateSubArea(FieldSubArea subArea, Integer userId);

    /** 停用分区，保留历史记录 */
    void deactivateSubArea(Integer subAreaId, Integer userId);

    /** 查询作业区下的分区列表 */
    List<FieldSubArea> listSubAreas(Integer areaId);
}
