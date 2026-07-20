package com.yoursite.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yoursite.dto.ApiResponse;
import com.yoursite.entity.ProjectLink;
import com.yoursite.mapper.ProjectLinkMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectLinkController {

    private final ProjectLinkMapper projectLinkMapper;

    public ProjectLinkController(ProjectLinkMapper projectLinkMapper) {
        this.projectLinkMapper = projectLinkMapper;
    }

    @GetMapping
    public ApiResponse<List<ProjectLink>> list() {
        return ApiResponse.success(projectLinkMapper.selectList(
                new LambdaQueryWrapper<ProjectLink>()
                        .orderByAsc(ProjectLink::getSortOrder)));
    }
}
