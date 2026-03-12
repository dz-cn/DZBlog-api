package dz.cn.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import dz.cn.entity.DO.PostCategory;
import dz.cn.entity.VO.GetPostsVO;
import dz.cn.mapper.PostCategoryMapper;
import dz.cn.mapper.PostMapper;
import dz.cn.service.CategoryService;
import dz.cn.util.RedisCacheUtil;
import dz.cn.util.Result;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class CategoryServiceImpl implements CategoryService {

    @Resource
    private PostCategoryMapper postCategoryMapper;

    @Resource
    private PostMapper postMapper;

    @Resource
    private RedisCacheUtil redisCacheUtil;

    @Value("${redis-cache.time}")
    private Long CACHE_OUT_TIME;

    @Value("${redis-cache.unit}")
    private String TIME_UNIT;

    @Value("${redis-cache.retry}")
    private Integer RETRY_COUNT;

    @Override
    public Result<?> getAllCategory() {
        List<PostCategory> postCategories = redisCacheUtil.queryToListByString(
                "category-",
                "all",
                PostCategory.class,
                () -> postCategoryMapper.selectAllCategory(),
                CACHE_OUT_TIME,
                TimeUnit.valueOf(TIME_UNIT),
                RETRY_COUNT
        );
        return Result.OK.data(postCategories);
    }

    @Override
    public Result<?> getPostByCategory(Integer pageNum, Integer pageSize, List<Long> ids) {
        long[] idArray = new long[0];
        if(ids != null && !ids.isEmpty())
            idArray = ids.stream().mapToLong(Long::longValue).toArray();
        Page<GetPostsVO> page = new Page<>(pageNum, pageSize);
        List<GetPostsVO> postList = redisCacheUtil.queryToListByHash(
                "category-",
                "page",
                pageNum + "-" + pageSize + "-" + Arrays.toString(idArray),
                GetPostsVO.class,
                () -> ids == null || ids.isEmpty() ? postMapper.getPostList(page, null) : postMapper.getPostList(page, ids),
                CACHE_OUT_TIME,
                TimeUnit.valueOf(TIME_UNIT),
                RETRY_COUNT
        );
        return Result.OK.data(postList);
    }
}
