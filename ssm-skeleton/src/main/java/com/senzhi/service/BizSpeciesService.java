package com.senzhi.service;

import com.senzhi.entity.BizSpecies;
import com.github.pagehelper.PageInfo;
import java.util.List;

public interface BizSpeciesService {
    BizSpecies getById(Integer speciesId);
    PageInfo<BizSpecies> list(String keyword, String category, Integer taxonId, int pageNum, int pageSize);
    List<BizSpecies> listByTaxonId(Integer taxonId);
    boolean create(BizSpecies species);
    boolean update(BizSpecies species);
    boolean delete(Integer speciesId);
}
