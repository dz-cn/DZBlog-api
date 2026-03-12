package dz.cn.service;

import dz.cn.util.Result;

import java.util.List;


public interface CategoryService {

    /**
     * 获取所有分类
     * @return 所有分类
     */
    Result<?> getAllCategory();

    /**
     * 根据指定类型的id查新特定分类下的帖子
     * @param id 分类id
     * @return  特定分类下的帖子
     */
    Result<?> getPostByCategory(Integer pageNum, Integer pageSize, List<Long> id);
}
