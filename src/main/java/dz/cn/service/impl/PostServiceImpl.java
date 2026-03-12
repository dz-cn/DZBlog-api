package dz.cn.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import dz.cn.entity.DO.Post;
import dz.cn.entity.DO.PostCategory;
import dz.cn.entity.DO.PostTag;
import dz.cn.entity.DO.PostTimeLine;
import dz.cn.entity.VO.*;
import dz.cn.mapper.PostCategoryMapper;
import dz.cn.mapper.PostMapper;
import dz.cn.mapper.PostTagMapper;
import dz.cn.mapper.PostTimeLineMapper;
import dz.cn.service.PostService;
import dz.cn.util.*;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
* @author dz_cn
* @description 针对表【post】的数据库操作Service实现
    * @createDate 2025-11-18 16:53:22
*/
@Slf4j
@Service
public class PostServiceImpl implements PostService {

    @Resource
    private PostMapper postMapper;

    @Resource
    private PostTagMapper postTagMapper;

    @Resource
    private PostCategoryMapper postCategoryMapper;

    @Resource
    private MinioFileUtil minioFileUtil;

    @Resource
    private RedisCacheUtil redisCacheUtil;

    @Resource
    private PostTimeLineMapper postTimeLineMapper;

    @Resource
    private TimeLineDescriptionBuildUtil timeLine;

    @Resource
    private RedisUtil redisUtil;

    @Value("${redis-cache.time}")
    private Long CACHE_OUT_TIME;

    @Value("${redis-cache.unit}")
    private String TIME_UNIT;

    @Value("${redis-cache.retry}")
    private Integer RETRY_COUNT;


    @Override
    @SuppressWarnings("unchecked")
    public Result<?> getPosts(Integer pageNum, Integer pageSize) {
        Page<GetPostsVO> page = redisCacheUtil.queryToObjectByHash(
                "post-",
                "home-list",
                pageNum + "::" + pageSize,
                Page.class,
                () -> {
                    Page<GetPostsVO> tempPage = new Page<>(pageNum, pageSize);
                    List<GetPostsVO> temp = postMapper.getPostList(tempPage,null);
                    tempPage.setRecords(temp);
                    return tempPage;
                },
                CACHE_OUT_TIME,
                TimeUnit.valueOf(TIME_UNIT),
                RETRY_COUNT
        );
        return Result.OK.data(page);
    }

    @Override
    public Result<?> getPostById(Long id, Integer chunkId) {
        // 利用 Hash 的自增机制，获取帖子浏览次数
        Long viewCount = redisUtil.HASH.increment("post-view-count", id, 1L);
        // 获取帖子实体
        PostByIdVO postByIdVO = redisCacheUtil.queryToObjectByString(
                "post-",
                id,
                PostByIdVO.class,
                () -> {
                    PostByIdVO postInfoById = postMapper.getPostInfoById(id);
                    // 当更新帖子缓存时，顺便更新一下数据库中的浏览量
                    postMapper.update(null, new UpdateWrapper<Post>()
                            .eq("id", postInfoById.getId())
                            .set("view_count", viewCount));
                    return postInfoById;
                },
                CACHE_OUT_TIME,
                TimeUnit.valueOf(TIME_UNIT),
                RETRY_COUNT
        );

        postByIdVO.setViewCount(viewCount);

        // 获取帖子内容
        String content = redisCacheUtil.queryBigStringByChunks(
                "post-content-",
                id,
                () -> postMapper.getPostContentById(id),
                CACHE_OUT_TIME,
                TimeUnit.valueOf(TIME_UNIT),
                RETRY_COUNT,
                chunkId,
                1024 * 15
        );

        postByIdVO.setContent(content);
        return Result.OK.data(postByIdVO);
    }

    @Override
    @Transactional
    public Result<?> pushPost(String content, String title, String tag, String category, String summary, String cover, Long postId) {
        // 判断标签的内容是不是存在
        PostTag postTag = postTagMapper.selectAllByTag(tag);
        if(postTag == null) {
            postTag = new PostTag(null, tag);
            postTagMapper.insert(postTag);
        }

        PostCategory postCategory = postCategoryMapper.selectAllByCategory(category);
        if(postCategory == null) {
            postCategory = new PostCategory(null, category);
            postCategoryMapper.insert(postCategory);
        }


        Post post = new Post();
        post.setId(postId);
        post.setContent(content);
        post.setTitle(title);
        post.setTagId(postTag.getId());
        post.setCategoryId(postCategory.getId());
        post.setCover(cover);
        post.setUpdateTime(new Date());
        // 自动过滤掉含有md文档的格式，只保留正常的字符
        summary = (summary != null && !summary.isEmpty()) ? summary : timeLine.getSummary(content + ",tag: " + postTag.getTag() + ",category: " + postCategory.getCategory() + ",title" + title);
        post.setSummary(summary);

        if(postId == null) {
            post.setPublishTime(new Date());
            postMapper.insert(post);
            getPostTimeLine(post,null,tag,category);
        } else {
            Post oldPost = postMapper.selectById(postId);
            postMapper.updateById(post);
            getPostTimeLine(post,oldPost,tag,category);
        }
        return Result.CREATED;
    }

    @Override
    public Result<?> searchTags(String content,String type) {
        List<SearchTagOrCategory> search;
        if("tag".equals(type)) {
            search = redisCacheUtil.queryToListByHash(
                    "SearchTagOrCategory-",
                    type,
                    content,
                    SearchTagOrCategory.class,
                    ()-> postTagMapper.searchTags(content),
                    CACHE_OUT_TIME,
                    TimeUnit.valueOf(TIME_UNIT),
                    RETRY_COUNT
            );
        } else if("category".equals(type)){
            search = redisCacheUtil.queryToListByHash(
                    "SearchTagOrCategory-",
                    type,
                    content,
                    SearchTagOrCategory.class,
                    ()-> postCategoryMapper.searchCategories(content),
                    CACHE_OUT_TIME,
                    TimeUnit.valueOf(TIME_UNIT),
                    RETRY_COUNT
            );
        } else {
            return Result.BAD_REQUEST;
        }
        return Result.OK.data(search);
    }

    @Override
    public Result<?> upload(MultipartFile file, Boolean isAsync) {
        try {
            String[] name = Objects.requireNonNull(file.getOriginalFilename()).split("\\.");
            String url = minioFileUtil.ordinaryUploadFile(
                    file.getInputStream(),
                    file.getSize(),
                    "",
                    "." + name[name.length-1],
                    file.getContentType(),
                    isAsync
            );
            return Result.CREATED.data(url);
        } catch (Exception e) {
            log.error("图片上传失败",e);
            return Result.BAD_REQUEST;
        }
    }

    @Override
    public Result<?> getMaxLen() {
        Long maxLen = redisCacheUtil.queryToObjectByString(
                "global-",
                "max-len",
                Long.class,
                () -> postMapper.getMaxLen(),
                CACHE_OUT_TIME,
                TimeUnit.valueOf(TIME_UNIT),
                RETRY_COUNT
        );
        maxLen = maxLen == null ? 0 : maxLen;
        return Result.OK.data(maxLen);
    }

    @Override
    public Result<?> getPostAllWorldsCount() {
        Long count = redisCacheUtil.queryToObjectByString(
                "global-",
                "all-post-worlds-count",
                Long.class,
                () -> postMapper.getPostAllWorldsCount(),
                CACHE_OUT_TIME,
                TimeUnit.valueOf(TIME_UNIT),
                RETRY_COUNT
        );
        count = count == null ? 0 : count;
        return Result.OK.data(count);
    }

    @Override
    public Result<?> getPostEditorById(Long postId) {
        PostEditorVO post = redisCacheUtil.queryToObjectByString(
                "post-editor-",
                postId,
                PostEditorVO.class,
                () -> new PostEditorVO(postMapper.selectById(postId),postMapper.getPostInfoById(postId)),
                CACHE_OUT_TIME,
                TimeUnit.valueOf(TIME_UNIT),
                RETRY_COUNT
        );
        return Result.OK.data(post);
    }

    @Override
    public Result<?> getPostTimeLine(Long postLineId,Long postId) {
        List<PostTimeLine> postTimeLines = redisCacheUtil.queryToListByString(
                "post-time-line-inner-",
                postId,
                PostTimeLine.class,
                () -> postTimeLineMapper.selectAllOrderByTime(postId),
                CACHE_OUT_TIME,
                TimeUnit.valueOf(TIME_UNIT),
                RETRY_COUNT
        );
        Result<?> postRes = getPostEditorById(postId);
        if(postRes == null || postTimeLines == null || postTimeLines.isEmpty()) {
            return Result.NOT_FOUND;
        }
        PostEditorVO post = (PostEditorVO) postRes.getData();
        PostByIdVO postVO = redisCacheUtil.queryToObjectByString(
          "post-time-line-version-",
                postId + "-" + postLineId,
                PostByIdVO.class,
                () -> {
                    PostByIdVO postByIdVO = new PostByIdVO();
                    String content = post.getContent();
                    String title = post.getTitle();
                    String category = post.getCategory();
                    String tag = post.getTag();
                    for(PostTimeLine p : postTimeLines) {
                        category = p.getPostCategoryUpdate() == null ? category : p.getPostCategoryUpdate();
                        tag = p.getPostTagUpdate() == null ? tag : p.getPostTagUpdate();
                        if(Objects.equals(p.getId(), postLineId)) {
                            postByIdVO.setId(postId);
                            postByIdVO.setTitle(title);
                            postByIdVO.setContent(content);
                            postByIdVO.setPublishTime(p.getPostTimeUpdate());
                            postByIdVO.setUpdateTime(p.getPostTimeUpdate());
                            postByIdVO.setCategory(category);
                            postByIdVO.setTag(tag);
                            postByIdVO.setViewCount(0L);
                            postByIdVO.setWordCount((long) removeMarkdownFormatting(content).length());
                            break;
                        }
                        content = applyKey(content,p.getPostContentUpdate());
                        title = applyKey(title,p.getPostTitleUpdate());
                    }
                    return postByIdVO;
                },
                CACHE_OUT_TIME,
                TimeUnit.valueOf(TIME_UNIT),
                RETRY_COUNT
        );

        return Result.OK.data(postVO);
    }

    @Override
    public Result<?> getTimeLineDescription(long postId) {
        List<TimeLineDescriptionVO> res = redisCacheUtil.queryToListByString(
                "post-time-line-description-",
                postId,
                TimeLineDescriptionVO.class,
                () -> postTimeLineMapper.selectDescriptionById(postId),
                CACHE_OUT_TIME,
                TimeUnit.valueOf(TIME_UNIT),
                RETRY_COUNT
        );
        return Result.OK.data(res);
    }

    /**
     * 删去markdown格式
     * @param text 文本
     * @return 去除格式后的文本
     */
    private String removeMarkdownFormatting(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        text = text.trim();

        return text
                .replaceAll("^#+\\s*", "")
                .replaceAll("\\*\\*([^*]+)\\*\\*", "$1")
                .replaceAll("__(.+)__", "$1")
                .replaceAll("\\*([^*]+)\\*", "$1")
                .replaceAll("_([^_]+)_", "$1")
                .replaceAll("`([^`]+)`", "$1")
                .replaceAll("\\[([^]]+)]\\([^)]+\\)", "$1")
                .replaceAll("!\\[([^]]*)]\\([^)]+\\)", "")
                .replaceAll("^>\\s*", "")
                .replaceAll("~~([^~]+)~~", "$1")
                .trim()
                .replaceAll(" ","");
    }

    private void getPostTimeLine(Post newPost,Post oldPost,String tag,String category) {
        PostTimeLine postTimeLine = new PostTimeLine();
        postTimeLine.setPostId(newPost.getId());
        postTimeLine.setPostSummaryUpdate(0);
        if(oldPost != null) {
            // 文章的分类
            if(!Objects.equals(newPost.getCategoryId(), oldPost.getCategoryId())) {
                postTimeLine.setPostCategoryUpdate(category);
            }

            // 文章的标签
            if(!Objects.equals(newPost.getTagId(), oldPost.getTagId())) {
                postTimeLine.setPostTagUpdate(tag);
            }

            // 文章的封面
            if(!oldPost.getCover().equals(newPost.getCover())) {
                postTimeLine.setPostCoverUpdate(newPost.getCover());
            }

            // 文章的简介
            if(!oldPost.getSummary().equals(newPost.getSummary())) {
                postTimeLine.setPostSummaryUpdate(1);
            }

            // 文章的标题
            if(!oldPost.getTitle().equals(newPost.getTitle())) {
                String titleKey = generateKey(oldPost.getTitle(), newPost.getTitle());
                postTimeLine.setPostTitleUpdate(titleKey);
            }

            // 文章的内容
            if(!oldPost.getContent().equals(newPost.getContent())) {
                String contentKey = generateKey(oldPost.getContent(), newPost.getContent());
                postTimeLine.setPostContentUpdate(contentKey);
            }

            String description = timeLine.getSecondMsg(newPost + "category: " + category + ",tag: " + tag, oldPost.toString());
            postTimeLine.setDescription(description);
        } else {
            String titleKey = generateKey(newPost.getTitle(), newPost.getTitle());
            postTimeLine.setPostTitleUpdate(titleKey);
            String contentKey = generateKey(newPost.getContent(), newPost.getContent());
            postTimeLine.setPostContentUpdate(contentKey);
            postTimeLine.setPostTimeUpdate(newPost.getPublishTime());
            postTimeLine.setPostCategoryUpdate(category);
            postTimeLine.setPostTagUpdate(tag);
            postTimeLine.setPostCoverUpdate(newPost.getCover());
            String firstMsg = timeLine.getFirstMsg(newPost + "category: " + category + ",tag: " + tag);
            postTimeLine.setDescription(firstMsg);
        }
        postTimeLineMapper.insert(postTimeLine);
    }

    private static String generateKey(String A, String B) {
        if (A == null || B == null) {
            throw new IllegalArgumentException("Input strings cannot be null");
        }
        if (A.isEmpty()) return "";

        StringBuilder key = new StringBuilder();
        StringBuilder insertBuffer = new StringBuilder(); // 缓存连续的Insert字符
        int i = 0; // 当前A的索引

        while (i < A.length()) {
            int maxLen = 0;
            int bestStart = -1;

            // 在B中搜索以A[i]开头的最长公共子串（保留原逻辑，可按需优化性能）
            for (int j = 0; j < B.length(); j++) {
                int len = 0;
                while (i + len < A.length() && j + len < B.length() && A.charAt(i + len) == B.charAt(j + len)) {
                    len++;
                }
                if (len > maxLen) {
                    maxLen = len;
                    bestStart = j;
                }
            }

            if (maxLen > 0) {
                // 先处理缓存的Insert字符（如果有）
                if (!insertBuffer.isEmpty()) {
                    key.append("❁").append(insertBuffer);
                    insertBuffer.setLength(0); // 清空缓冲区
                }
                // 生成C操作
                key.append("⓿").append(bestStart).append("☆").append(maxLen);
                i += maxLen;
            } else {
                // 连续Insert字符存入缓冲区，不立即生成I操作
                insertBuffer.append(A.charAt(i));
                i++;
            }
        }

        // 处理遍历结束后剩余的Insert字符
        if (!insertBuffer.isEmpty()) {
            key.append("❁").append(insertBuffer);
        }

        return key.toString();
    }

    private static String applyKey(String B, String key) {
        if (key == null) {
            return B;
        }
        if(B == null) {
            return null;
        }

        if (key.isEmpty()) return "";

        StringBuilder result = new StringBuilder();
        int index = 0; // 当前密钥的解析位置

        while (index < key.length()) {
            char op = key.charAt(index);
            index++;

            if (op == '⓿') {
                // 查找逗号位置（解析C操作：C{start},{len}）
                int commaIndex = key.indexOf('☆', index);
                if (commaIndex == -1) {
                    log.error("密钥格式无效：复制作中缺少逗号");
                    return null;
                }

                // 解析start
                int start;
                try {
                    start = Integer.parseInt(key.substring(index, commaIndex));
                } catch (NumberFormatException e) {
                    log.error("密钥格式无效：start不是有效的数字");
                    return null;
                }
                index = commaIndex + 1;

                // 解析length（直到下一个操作符）
                int lenEnd = index;
                while (lenEnd < key.length() && Character.isDigit(key.charAt(lenEnd))) {
                    lenEnd++;
                }
                int length;
                try {
                    length = Integer.parseInt(key.substring(index, lenEnd));
                } catch (NumberFormatException e) {
                    log.error("密钥格式无效：length不是有效的数字");
                    return null;
                }
                index = lenEnd; // 跳到下一个操作符

                // 复制B中的子串
                if (start < 0 || start + length > B.length()) {
                    log.error("密钥格式无效：Copy操作超出范围");
                    return null;
                }
                result.append(B, start, start + length);
            } else if (op == '❁') {
                // 解析I操作：读取到下一个操作符（C/I）前的所有字符
                int iEnd = index;
                while (iEnd < key.length() && key.charAt(iEnd) != '⓿' && key.charAt(iEnd) != '❁') {
                    iEnd++;
                }
                // 截取I后的连续插入字符
                String insertStr = key.substring(index, iEnd);
                if (insertStr.isEmpty()) {
                    log.error("密钥格式无效：Insert操作为空");
                    return null;
                }
                result.append(insertStr);
                index = iEnd; // 跳到下一个操作符
            } else {
                log.error("密钥格式无效：未知操作符");
                return null;
            }
        }

        return result.toString();
    }
}




