import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 文章首次发布回忆感文案生成器（颜文字版）
 * 特性：回忆向语言+温和颜文字、自定义文章名、防重复缓存、线程安全
 */
public class Test {
    // 防重复缓存：key=文案，value=最后生成时间戳（避免短时间重复）
    private static final Map<String, Long> CACHE = new ConcurrentHashMap<>(32);
    // 缓存清理阈值（超过20条触发过期清理）
    private static final int CACHE_CLEAN_THRESHOLD = 20;
    // 缓存过期时间（1分钟，过期自动清理）
    private static final long CACHE_EXPIRE_TIME = 60 * 1000L;
    // 线程安全随机数生成器
    private static final Random RANDOM = new Random();
    // 缓存清理计数器
    private static final AtomicInteger CACHE_COUNTER = new AtomicInteger(0);

    // ==================== 回忆感+颜文字语言片段 ====================
    // 1. 主语片段（带温和颜文字，可替换文章名）
    private static final List<String> SUBJECT_TEMPLATES = Arrays.asList(
            "这篇藏了好久的《%s》(๑˃̵ᴗ˂̵)و",
            "翻出的这篇《%s》(｡･ω･｡)ﾉ♡",
            "承载着细碎美好回忆的《%s》✧٩(ˊωˋ*)و✧",
            "这份攒了许久心意的《%s》(｡˘•ε•˘｡)",
            "时隔许久终于整理好的《%s》(≧∇≦)ﾉ",
            "带着满满回忆的《%s》(๑•̀ㅂ•́)و✧",
            "这篇珍藏了很久的《%s》(｡･ω･｡)"
    );

    // 2. 核心动作（首次发布，回忆感语气）
    private static final List<String> CORE_ACTIONS = Arrays.asList(
            "是第一次和大家见面呀，此前一直悄悄收着",
            "终于第一次分享出来了，藏了好些日子呢",
            "初次和大家见面，是攒了很久的小美好",
            "这是它第一次正式和大家见面，纪念此刻",
            "总算第一次发布出来了，也算圆了个小小心愿",
            "第一次对外分享，那些细碎的回忆都在里面",
            "是首度和大家见面哦，盼了好久的时刻"
    );

    // 3. 回忆感后缀（温和颜文字，增强氛围）
    private static final List<String> MEMORY_SUFFIX = Arrays.asList(
            "～",
            "✨",
            "～(｡･ω･｡)",
            "～(๑˃̵ᴗ˂̵)و",
            "｜回忆存档(≧∇≦)ﾉ",
            "～愿被温柔收藏✧٩(ˊωˋ*)و✧"
    );

    /**
     * 生成回忆感+颜文字的“首次发布文章”文案
     * @param articleName 文章名称（传null/空则默认“随笔”）
     * @return 语义一致、有回忆感且不重复的文案
     */
    public static String generateMemoryReleaseMsg(String articleName) {
        // 处理默认文章名
        String realName = (articleName == null || articleName.trim().isEmpty())
                ? "随笔" : articleName.trim();

        // 清理过期缓存（避免内存溢出）
        cleanExpiredCache();

        String msg;
        // 循环生成，直到拿到未缓存的文案（保证不重复）
        do {
            // 随机拼接片段
            String subject = String.format(
                    SUBJECT_TEMPLATES.get(RANDOM.nextInt(SUBJECT_TEMPLATES.size())),
                    realName
            );
            String action = CORE_ACTIONS.get(RANDOM.nextInt(CORE_ACTIONS.size()));
            String suffix = MEMORY_SUFFIX.get(RANDOM.nextInt(MEMORY_SUFFIX.size()));
            msg = subject + action + suffix;
        } while (CACHE.containsKey(msg));

        // 存入缓存，记录生成时间
        CACHE.put(msg, System.currentTimeMillis());
        CACHE_COUNTER.incrementAndGet();
        return msg;
    }

    /**
     * 重载方法：默认生成“随笔”的回忆感文案
     */
    public static String generateMemoryReleaseMsg() {
        return generateMemoryReleaseMsg(null);
    }

    /**
     * 清理过期缓存（线程安全）
     */
    private static void cleanExpiredCache() {
        if (CACHE_COUNTER.get() >= CACHE_CLEAN_THRESHOLD) {
            long now = System.currentTimeMillis();
            // 移除过期的缓存项
            CACHE.entrySet().removeIf(entry -> now - entry.getValue() > CACHE_EXPIRE_TIME);
            // 重置计数器
            CACHE_COUNTER.set(0);
        }
    }

    // 测试示例：生成10条不同的回忆感+颜文字文案
    public static void main(String[] args) {
        System.out.println("🌿 回忆感+颜文字 首次发布文案生成测试 🌿");
        for (int i = 1; i <= 20; i++) {
            // 自定义文章名示例：“夏日旧时光”
            String msg = generateMemoryReleaseMsg("夏日旧时光");
            System.out.println(String.format("第%d条：%s", i, msg));
        }
    }
}