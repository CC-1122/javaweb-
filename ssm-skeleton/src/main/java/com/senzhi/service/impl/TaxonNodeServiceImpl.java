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
import java.util.Set;
import java.util.HashSet;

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
        Set<Integer> visited = new HashSet<Integer>();
        for (TaxonNode root : roots) visited.add(root.getTaxonId());
        while (!queue.isEmpty()) {
            TaxonNode cur = queue.poll();
            List<TaxonNode> children = taxonMapper.selectChildren(cur.getTaxonId(), category);
            for (TaxonNode child : children) {
                if (visited.add(child.getTaxonId())) {
                    all.add(child);
                    queue.add(child);
                }
            }
        }
        return all;
    }

    @Override
    public List<TaxonNode> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return new ArrayList<TaxonNode>();
        String clean = keyword.trim();
        if (clean.length() > 80) throw new BusinessException("搜索关键词过长");
        return taxonMapper.selectByNameLike(clean);
    }

    @Override
    public String buildPathToRoot(Integer taxonId) {
        StringBuilder sb = new StringBuilder();
        Integer cur = taxonId;
        Set<Integer> visited = new HashSet<Integer>();
        while (cur != null) {
            if (!visited.add(cur)) throw new BusinessException("分类结构存在循环，已停止读取");
            TaxonNode n = taxonMapper.selectById(cur);
            if (n == null) throw new BusinessException("分类节点不存在: " + cur);
            if (sb.length() > 0) sb.insert(0, " > ");
            sb.insert(0, n.getCnName());
            cur = n.getParentId();
        }
        return sb.toString();
    }
}
