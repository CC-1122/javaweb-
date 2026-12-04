package com.senzhi.controller;

import com.senzhi.common.result.Result;
import com.senzhi.entity.BizSpecies;
import com.senzhi.entity.CommunityPost;
import com.senzhi.service.BizSpeciesService;
import com.senzhi.service.CommunityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/** 首页数据：推荐物种、已发布科普、社区动态 */
@RestController
@RequestMapping("/api/home")
public class HomeController {

    @Autowired private BizSpeciesService speciesService;
    @Autowired private CommunityService communityService;

    @GetMapping("/feed")
    public Result<Map<String, Object>> feed() {
        Map<String, Object> data = new HashMap<String, Object>();
        java.util.List<BizSpecies> species = speciesService.list(null, null, null, 1, 4).getList();
        java.util.List<CommunityPost> science = communityService.listPosts("SCIENCE", "PUBLISHED", null, 1, 4).getList();
        java.util.List<CommunityPost> community = communityService.listPosts(null, "PUBLISHED", null, 1, 6).getList();
        data.put("species", species);
        data.put("science", science);
        data.put("community", community);
        return Result.ok(data);
    }
}
