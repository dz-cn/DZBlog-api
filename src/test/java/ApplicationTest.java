
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import dz.cn.DZBlogApplication;
import dz.cn.entity.DO.Post;
import dz.cn.entity.DO.PostTimeLine;
import dz.cn.mapper.PostMapper;
import dz.cn.mapper.PostTimeLineMapper;
import dz.cn.util.RedisUtil;
import dz.cn.util.TimeLineDescriptionBuildUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.ollama.api.ThinkOption;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@Slf4j
@SpringBootTest(classes = DZBlogApplication.class)
public class ApplicationTest {

    @Resource
    private PostMapper postMapper;

    @Resource
    private RedisUtil redisUtil;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private PostTimeLineMapper postTimeLineMapper;

    @Resource
    TimeLineDescriptionBuildUtil timeLine;

    @Resource
    private OllamaChatModel model;

    @Test
    public void deleteTest() throws InterruptedException {
            //deletePost(75);
    }

    @Test
    public void ollamaTest() {

//        String firstMsg = timeLine.getFirstMsg(p + " tag: 内存管理, category: 操作系统");
//        String secondMsg = timeLine.getSecondMsg(p,p2);
//        String summary = timeLine.getSummary(p);
//        System.out.println(secondMsg);
    }

    private boolean acquireLock(String lockKey) {
        //setIfAbsent() ：String的一个方法，如果key不存在，则设置value，返回true；
        //               如果key已经存在，则不做任何操作，返回false。
        return !Boolean.TRUE.equals(
                stringRedisTemplate.opsForValue()
                        .setIfAbsent(
                                "LOCK_KEY" + lockKey,
                                "value",
                                1L,
                                TimeUnit.MINUTES
                        )
        );
    }

    /**
     * 解锁
     */
    private void releaseLock(String lockKey){
        stringRedisTemplate.delete("LOCK_KEY" + lockKey);
    }

    /**
     * 删除文章
     */
    private void deletePost(Integer... ids) {
        for(long id : ids) {
            // 在数据库层面删除文章
            postMapper.deleteById(id);
            // 在缓存层面删除文章列表
            redisUtil.REDIS.delete("post-home-list");
            redisUtil.REDIS.delete("post-content-" + id);
            redisUtil.REDIS.delete("post-" + id);
            postTimeLineMapper.delete(Wrappers.lambdaQuery(PostTimeLine.class)
                    .eq(PostTimeLine::getPostId, id));
        }
        // 删除文章的访问量缓存
        redisUtil.HASH.delete("post-view-count", Arrays.asList(ids).toArray());
        log.info("共删除了 {} 篇文章",ids.length);
    }

}
