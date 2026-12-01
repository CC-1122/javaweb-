package com.senzhi.service;

import com.senzhi.entity.TaxonNode;
import java.util.List;

public interface TaxonNodeService {
    TaxonNode getById(Integer taxonId);
    List<TaxonNode> getChildren(Integer parentId, String category);
    List<TaxonNode> getFullTree(String category);
    List<TaxonNode> search(String keyword);
    String buildPathToRoot(Integer taxonId);
}
