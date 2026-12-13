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
// 职责：TaxonNodeService 的实现。提供按节点懒加载子节点、整树 BFS 展开、名称搜索与"从节点回溯到根"的路径拼接。
// 调用方：TaxonController、BizSpeciesServiceImpl；依赖：TaxonNodeMapper。
// 关键规则：遍历都带 visited 集合防环形父子关系死循环；关键词长度限制 80，超长直接拒绝，避免模糊查询打全表。
// 作者：森知团队
@Service
public class TaxonNodeServiceImpl implements TaxonNodeService {

    @Autowired private TaxonNodeMapper taxonMapper;

    @Override
    // 简单委托：按主键查节点，查不到返回 null。
    public TaxonNode getById(Integer taxonId) {
        return taxonMapper.selectById(taxonId);
    }

    @Override
    // 简单委托：只查直接子节点，前端逐层点开时调用（懒加载）。
    public List<TaxonNode> getChildren(Integer parentId, String category) {
        return taxonMapper.selectChildren(parentId, category);
    }

    @Override
    // 关键步骤：1. 取根节点入队；2. BFS 逐层查子节点；3. 用 visited 去重防止环形结构死循环；4. 返回扁平化后的全部节点。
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
    // 关键步骤：1. 空关键字直接返回空列表；2. 去空格并限长 80（超长抛"搜索关键词过长"）；3. 按名称模糊查询。
    public List<TaxonNode> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return new ArrayList<TaxonNode>();
        String clean = keyword.trim();
        if (clean.length() > 80) throw new BusinessException("搜索关键词过长");
        return taxonMapper.selectByNameLike(clean);
    }

    @Override
    // 关键步骤：1. 从当前节点出发逐级取 parentId；2. visited 防循环，发现回环抛异常；3. 每级名称插到字符串最前面，最终得到"界 > 门 > 纲"。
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
