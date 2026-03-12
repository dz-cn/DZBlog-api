package dz.cn.util;

import jakarta.annotation.Resource;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.ollama.api.ThinkOption;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

@Component
public class TimeLineDescriptionBuildUtil {

    @Resource
    private OllamaChatModel model;

    private static final String FIRST_MSG =
            """
            】请使用中文，并用回忆的语气，基于以下文章，生成100字左右的文章（不要超过100字）：
            1. 文字内容要求：这是新发布的第一篇文章，生成的文字必须包含文章的题目；
            2. 文字语气要求：根据文章的内容，揣测作者的心情，使用符合作者心情的语言创作；
            3. 文字格式要求：不要可以，而是自然融入颜文字，不使用表情符号，不出现summary/title等字段名；
            4. 时间提示：通过文字反映发布时间，不出现具体时间；
            """;

    private static final String SECOND_MSG =
            """
            请使用中文，并用回忆的语气，基于以下文章改动，生成100字左右的文字（不超过500字），改文字作为更改摘要：
            1. 主要对内容的修改的摘要。不要对简介，标题，标签的更改做出反应；
            2. 时间提示：通过文字反映修改时间，不出现具体时间；
            3. 格式要求：不要可以，而是自然融入颜文字，不使用表情符号，不出现summary/title等字段名；
            """;

    private static final String BUILD_SUMMARY =
            """
            】请使用中文，把以上内容总结成一个100字的简介。
            """;


    // 随机数生成器
    private static final Random RANDOM = new Random();

    // ==================== 首次发布相关配置 ====================
    /**
     * 第一次发布
     */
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

    // ==================== 修改字段相关配置（重构后） ====================
    // 1. 修改场景前缀模板（无重复“还记得”+多元回忆感）
    private static final List<String> MODIFY_PREFIX_TEMPLATES = Arrays.asList(
            "那年今日，为了%s做了调整呀",
            "翻着旧时光，想起曾改了%s的小细节",
            "暮然想起，当时特意调整了%s呢",
            "翻到旧记录，才记起改了%s的小插曲",
            "回望那天，细细打磨了%s的每一处",
            "偶然翻到记录，发现曾为%s改了许久",
            "忆起那段时光，认真调整了%s的模样",
            "翻着过往的痕迹，想起改了%s的点滴"
    );

    // 2. 修改场景后缀（温和颜文字，与首次发布风格统一）
    private static final List<String> MODIFY_SUFFIX = Arrays.asList(
            " (๑˃̵ᴗ˂̵)و",
            " (｡･ω･｡)ﾉ♡",
            " ✧٩(ˊωˋ*)و✧",
            " (｡˘•ε•˘｡)",
            " (≧∇≦)ﾉ",
            " (๑•̀ㅂ•́)و✧",
            " ～(｡･ω･｡)",
            " ～✨"
    );

    // 3. 无修改场景模板（无重复“还记得”+多元回忆感）
    private static final List<String> MODIFY_NO_CHANGE_TEMPLATES = Arrays.asList(
            "那年今日，竟没改动任何内容呢 (｡･ω･｡)",
            "翻着旧时光，发现这天啥都没调整呀 (๑˃̵ᴗ˂̵)و",
            "暮然想起，当时连一个字段都没动过 ✧٩(ˊωˋ*)و✧",
            "翻到旧记录，才发现这天啥修改都没做 (｡˘•ε•˘｡)",
            "回望那天，从头到尾都没改过半分呢 (≧∇≦)ﾉ",
            "偶然翻到记录，发现这天竟没碰任何内容～(๑•̀ㅂ•́)و✧",
            "忆起那段时光，啥调整都没做呀 ～✨",
            "翻着过往的痕迹，发现这天啥都没动过 (｡･ω･｡)ﾉ♡"
    );

    // 4. 字段名称映射（与参数对应）
    private static final String FIELD_CONTENT = "内容";
    private static final String FIELD_SUMMARY = "简介";
    private static final String FIELD_COVER = "封面";
    private static final String FIELD_TAG = "标签";
    private static final String FIELD_TYPE = "类型";
    private static final String FIELD_TITLE = "标题";

    // ==================== 公共方法 ====================
    /**
     * 生成回忆感+颜文字的“首次发布文章”文案
     * @param articleName 文章名称（传null/空则默认“随笔”）
     * @return 语义一致、有回忆感且不重复的文案
     */

    public static String generateFirstPutMsg(String articleName) {
        // 处理默认文章名
        String realName = (articleName == null || articleName.trim().isEmpty())
                ? "随笔" : articleName.trim();

        // 随机拼接片段
        String subject = String.format(
                SUBJECT_TEMPLATES.get(RANDOM.nextInt(SUBJECT_TEMPLATES.size())),
                realName
        );
        String action = CORE_ACTIONS.get(RANDOM.nextInt(CORE_ACTIONS.size()));
        String suffix = MEMORY_SUFFIX.get(RANDOM.nextInt(MEMORY_SUFFIX.size()));
        return subject + action + suffix;
    }

    /**
     * 生成修改字段的回忆感文案（包含所有为true的字段）
     * @param content 内容是否修改
     * @param summary 简介是否修改
     * @param cover 封面是否修改
     * @param tag 标签是否修改
     * @param type 类型是否修改
     * @param title 标题是否修改
     * @return 包含所有修改字段的回忆感文案
     */
    public static String generateModifyMsg(boolean content, boolean summary,
                                           boolean cover, boolean tag, boolean type, boolean title) {
        // 1. 收集所有被修改的字段
        List<String> modifiedFields = new ArrayList<>();
        if (content) modifiedFields.add(FIELD_CONTENT);
        if (summary) modifiedFields.add(FIELD_SUMMARY);
        if (cover) modifiedFields.add(FIELD_COVER);
        if (tag) modifiedFields.add(FIELD_TAG);
        if (type) modifiedFields.add(FIELD_TYPE);
        if (title) modifiedFields.add(FIELD_TITLE);

        // 2. 处理无修改字段的情况（随机选取无修改模板）
        if (modifiedFields.isEmpty()) {
            return MODIFY_NO_CHANGE_TEMPLATES.get(RANDOM.nextInt(MODIFY_NO_CHANGE_TEMPLATES.size()));
        }

        // 3. 拼接字段名称（自然流畅：1个直接用，2个用“和”，多个用“、”分隔最后一个用“和”）
        String fieldStr = buildFieldStr(modifiedFields);

        // 4. 随机选择前缀和后缀，拼接最终文案
        String prefix = MODIFY_PREFIX_TEMPLATES.get(RANDOM.nextInt(MODIFY_PREFIX_TEMPLATES.size()));
        String suffix = MODIFY_SUFFIX.get(RANDOM.nextInt(MODIFY_SUFFIX.size()));
        return String.format(prefix, fieldStr) + suffix;
    }

    public String getFirstMsg(String article) {
        OllamaChatOptions option = new OllamaChatOptions();
        option.setThinkOption(ThinkOption.ThinkBoolean.DISABLED);
        // 关键配置：限制最大令牌数（100字中文约需200-250令牌，预留少量冗余）
        //option.setMaxTokens(1500);
        // 可选：Ollama专属参数，与maxTokens功能一致，二选一即可
        //option.setNumPredict(1500);
//        option.setTemperature(0.3);
        Prompt prompt = Prompt.builder()
                .chatOptions(option)
                .content("【" + article + FIRST_MSG)
                .build();
        return model.call(prompt).getResult().getOutput().getText();
    }

    public String getSecondMsg(String newArticle,String oldArticle) {
        OllamaChatOptions option = new OllamaChatOptions();
        option.setThinkOption(ThinkOption.ThinkBoolean.DISABLED);
        // 关键配置：限制最大令牌数（100字中文约需200-250令牌，预留少量冗余）
        //option.setMaxTokens(1500);
        // 可选：Ollama专属参数，与maxTokens功能一致，二选一即可
        //option.setNumPredict(1500);
//        option.setTemperature(0.3);
        Prompt prompt = Prompt.builder()
                .chatOptions(option)
                .content("文章的新内容: 【" + newArticle + "】,旧文章内容: 【" + oldArticle + "】" + SECOND_MSG)
                .build();
        return model.call(prompt).getResult().getOutput().getText();
    }

    public String getSummary(String article) {
        OllamaChatOptions option = new OllamaChatOptions();
        option.setThinkOption(ThinkOption.ThinkBoolean.DISABLED);
        // 关键配置：限制最大令牌数（100字中文约需200-250令牌，预留少量冗余）
        //option.setMaxTokens(250);
        // 可选：Ollama专属参数，与maxTokens功能一致，二选一即可
        //option.setNumPredict(250);
        // 可选：提高温度参数（0-1），降低随机性，提升）输出稳定性（默认0.8，可调整为0.3
//        option.setTemperature(0.3);
        Prompt prompt = Prompt.builder()
                .chatOptions(option)
                .content("【" + article + BUILD_SUMMARY)
                .build();
        return model.call(prompt).getResult().getOutput().getText();
    }

    /**
     * 拼接字段名称，保证自然流畅
     * @param fields 字段列表
     * @return 拼接后的字段字符串
     */
    private static String buildFieldStr(List<String> fields) {
        int size = fields.size();
        if (size == 1) {
            return fields.get(0);
        } else if (size == 2) {
            return fields.get(0) + "和" + fields.get(1);
        } else {
            // 多个字段：前n-1个用、分隔，最后一个用“和”连接
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < size - 1; i++) {
                sb.append(fields.get(i)).append("、");
            }
            sb.append("和").append(fields.get(size - 1));
            return sb.toString();
        }
    }
}