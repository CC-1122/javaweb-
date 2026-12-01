package com.senzhi.service.impl;

import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.TaxonNode;
import com.senzhi.mapper.TaxonNodeMapper;
import com.senzhi.service.TaxonNodeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/** 生物分类树 Service —— 支持懒加载 + 完整路径 */
@Service
public class TaxonNodeServiceImpl implements TaxonNodeService {

    @Autowired private TaxonNodeMapper taxonMapper;

    @Override
    public TaxonNode getById(Integer taxonId) {
        return taxonMapper.selectById(taxonId);
    }

    @Override
    public List<TaxonNode> getChildren(Integer parentId, String category) {
        return taxonMapper.selectChildren(parentId, category);
    }

    @Override
    public List<TaxonNode> getFullTree(String category) {
        // BFS 逐层拉取
        List<TaxonNode> roots = taxonMapper.selectChildren(null, category);
        Queue<TaxonNode> queue = new LinkedList<>(roots);
        List<TaxonNode> all = new ArrayList<>(roots);
        while (!queue.isEmpty()) {
            TaxonNode cur = queue.poll();
            List<TaxonNode> children = taxonMapper.selectChildren(cur.getTaxonId(), category);
            if (!children.isEmpty()) {
                all.addAll(children);
                queue.addAll(children);
            }
        }
        return all;
    }

    @Override
    public List<TaxonNode> search(String keyword) {
        return taxonMapper.selectByNameLike(keyword);
    }

    @Override
    public String buildPathToRoot(Integer taxonId) {
        StringBuilder sb = new StringBuilder();
        Integer cur = taxonId;
        while (cur != null) {
            TaxonNode n = taxonMapper.selectById(cur);
            if (n == null) throw new BusinessException("分类节点不存在: " + cur);
            if (sb.length() > 0) sb.insert(0, " > ");
            sb.insert(0, n.getCnName());
            cur = n.getParentId();
        }
        return sb.toString();
    }
}
