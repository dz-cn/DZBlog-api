package dz.cn.service;

import dz.cn.util.Result;
import org.springframework.web.multipart.MultipartFile;

/**
* @author dz_cn
* @description 针对表【post】的数据库操作Service
* @createDate 2025-11-18 16:53:22
*/
public interface PostService {

    /**
     * 获取文章列表
     * @param pageNum 页码
     * @param pageSize 页大小
     * @return 文章列表
     */
    Result<?> getPosts(Integer pageNum, Integer pageSize);


    /**
     * 根据id获取单个文章
     *
     * @param id 文章id
     * @param chunkId 分块id
     * @return 文章
     */
    Result<?> getPostById(Long id, Integer chunkId);

    /**
     * 发布文章
     *
     * @param content  文章内容
     * @param title    文章标题
     * @param tag      文章标签
     * @param category 文章分类
     * @param summary  概要
     * @param cover    文章封面
     * @param postId 文章id
     * @return 是否成功
     */
    Result<?> pushPost(String content, String title, String tag, String category, String summary, String cover, Long postId);


    /**
     * 搜索
     * @param content 内容
     * @param type 标签、分类
     * @return 标签或分类列表
     */
    Result<?> searchTags(String content,String type);

    /**
     * 获取文章最大字符数
     * @return 文章最大字符数
     */
    Result<?> getMaxLen();

    /**
     * 上传文件
     *
     * @param file 文件
     * @param isAsync 是否异步
     * @return 返回回显的URL
     */
    Result<?> upload(MultipartFile file, Boolean isAsync);

    /**
     * 获取文章总字数
     * @return 文章总字数
     */
    Result<?> getPostAllWorldsCount();

    /**
     * 获取文章编辑器
     * @param postId 文章id
     * @return 编辑器
     */
    Result<?> getPostEditorById(Long postId);

    /**
     * 根据时间线id获取该文章的历史版本
     * @return 历史版本
     */
    Result<?> getPostTimeLine(Long postLineId,Long postId);

    /**
     * 获取时间线详情
     * @param postId 时间线id
     * @return 时间线详情
     */
    Result<?> getTimeLineDescription(long postId);
}
