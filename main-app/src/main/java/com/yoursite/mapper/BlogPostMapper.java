package com.yoursite.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yoursite.entity.BlogPost;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BlogPostMapper extends BaseMapper<BlogPost> {

    @Select("SELECT bp.* FROM blog_post bp WHERE bp.status = 1 " +
            "ORDER BY bp.created_at DESC")
    IPage<BlogPost> findPublished(Page<BlogPost> page);
}
