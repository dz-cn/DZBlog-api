package dz.cn.controller;

import com.alibaba.fastjson2.JSON;
import dz.cn.annotation.AutoLog;
import dz.cn.annotation.QPSLimit;
import dz.cn.annotation.ReloadCache;
import dz.cn.entity.DTO.PushPostDTO;
import dz.cn.service.PostService;
import dz.cn.util.Result;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@RestController
public class PostController {

    @Resource
    private PostService postService;

    @AutoLog
    @QPSLimit
    @GetMapping("/getPosts")
    public Result<?> getPosts(Integer pageNum, Integer pageSize) {
        // 参数的正确性判断
        if(pageNum == null || pageSize == null || pageNum < 1 || pageSize < 1)
            return Result.BAD_REQUEST;
        return postService.getPosts(pageNum, pageSize);
    }

    @AutoLog
    @QPSLimit
    @GetMapping("/getPostById")
    public Result<?> getPostById(String postId,String chunk) {
        // 参数的判空
        if(postId == null || postId.isEmpty() || chunk == null || chunk.isEmpty())
            return Result.BAD_REQUEST;

        // 参数转换判断
        long idLong;
        try {
            idLong = Long.parseLong(postId);
            Integer chunkId = Integer.parseInt(chunk);
            return postService.getPostById(idLong,chunkId);
        } catch (NumberFormatException e) {
            return Result.BAD_REQUEST;
        }
    }

    @AutoLog
    @QPSLimit
    @GetMapping("/getPostEditorById")
    public Result<?> getPostEditorById(String postId) {
        long idLong;
        try {
            idLong = Long.parseLong(postId);
            return postService.getPostEditorById(idLong);
        } catch (NumberFormatException e) {
            return Result.BAD_REQUEST;
        }
    }

    @AutoLog
    @QPSLimit
    @ReloadCache(
            value = {
                "post-home-list",
                "SearchTagOrCategory-category",
                "SearchTagOrCategory-tag",
                "global-max-len",
                "global-all-post-worlds-count",
                "#pushPostDTO.id != null ? 'post-' + #pushPostDTO.id : null",
                "#pushPostDTO.id != null ? 'post-editor-' + #pushPostDTO.id : null",
                "#pushPostDTO.id != null ? 'post-content-' + #pushPostDTO.id : null",
                "#pushPostDTO.id != null ? 'post-time-line-description-' + #pushPostDTO.id : null",
                "#pushPostDTO.id != null ? 'post-time-line-inner-' + #pushPostDTO.id : null"
            },
            code = 201
    )
    @PostMapping("/pushPost")
    public Result<?> pushPost(@RequestBody PushPostDTO pushPostDTO, HttpServletRequest request) {
        String content = pushPostDTO.getContent();
        String title = pushPostDTO.getTitle();
        String tag = pushPostDTO.getTag();
        String category = pushPostDTO.getCategory();
        String summary = pushPostDTO.getSummary();
        String cover = pushPostDTO.getCover();
        String id = pushPostDTO.getId();

        //todo： 限制能修改和发布帖子的 ip，也就是只允许本机修和发布
        String remoteHost = request.getRemoteHost();
        if(remoteHost == null) {
            remoteHost = (String) JSON.parseObject(request.toString(), Map.class).get("ip");
        }
        if (!"0:0:0:0:0:0:0:1".equals(remoteHost) && !"127.0.0.1".equals(remoteHost)) {
            // 不通过，只允许本机修改和发布
            return Result.FORBIDDEN;
        }

        // 参数判空
        if(
                content == null || content.isEmpty() ||
                title == null || title.isEmpty() ||
                tag == null || tag.isEmpty() ||
                category == null || category.isEmpty() ||
                cover == null || cover.isEmpty()
        )
            return Result.BAD_REQUEST;
        Long postId = null;
        if(id != null && !id.isEmpty()) postId = Long.parseLong(id);
        return postService.pushPost(content, title, tag, category,summary, cover,postId);
    }

    @AutoLog
    @QPSLimit
    @GetMapping("/searchTagsOrCategories")
    public Result<?> searchTagsOrCategories(String content,String type) {
        return postService.searchTags(content,type);
    }


    @AutoLog
    @QPSLimit
    @PostMapping("/upload")
    public Result<?> upload(MultipartFile file,String isAsync){
        if(file == null || file.isEmpty() || isAsync == null || isAsync.isEmpty())
            return Result.BAD_REQUEST;
        return postService.upload(file,"true".equals(isAsync));
    }


    @AutoLog
    @QPSLimit
    @GetMapping("/getMaxLen")
    public Result<?> getMaxLen(){
        return postService.getMaxLen();
    }

    @AutoLog
    @QPSLimit
    @GetMapping("/getPostAllWorldsCount")
    public Result<?> getPostAllWorldsCount(){
        return postService.getPostAllWorldsCount();
    }

    @AutoLog
    @QPSLimit
    @GetMapping("/getPostTimeLine")
    public Result<?> getPostTimeLine(String postLineId,String postId){
        if(postLineId == null || postLineId.isEmpty() || postId == null || postId.isEmpty())
            return Result.BAD_REQUEST;
        long postIdLong = Long.parseLong(postId);
        long postLineIdLong = Long.parseLong(postLineId);
        return postService.getPostTimeLine(postLineIdLong,postIdLong);
    }

    @AutoLog
    @QPSLimit
    @GetMapping("/getTimeLineDescription")
    public Result<?> getTimeLineDescription(String postId) {
        if(postId == null || postId.isEmpty())
            return Result.BAD_REQUEST;
        return postService.getTimeLineDescription(Long.parseLong(postId));
    }
}
