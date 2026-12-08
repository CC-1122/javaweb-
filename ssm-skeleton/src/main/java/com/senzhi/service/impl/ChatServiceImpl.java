package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BatchResult;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.AnswerReference;
import com.senzhi.entity.BizSpecies;
import com.senzhi.entity.ChatMessage;
import com.senzhi.entity.ChatSession;
import com.senzhi.entity.KnowledgeEntity;
import com.senzhi.mapper.AnswerReferenceMapper;
import com.senzhi.mapper.BizSpeciesMapper;
import com.senzhi.mapper.ChatMessageMapper;
import com.senzhi.mapper.ChatSessionMapper;
import com.senzhi.mapper.KnowledgeEntityMapper;
import com.senzhi.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 知道智能问答：任务书 §5(4)(5) 规定的「关键词匹配 + 模板生成 + 引用溯源」。
 *
 * <p>匹配顺序：物种档案 → 知识条目 → 主题关键词打分 → 范围提示（兜底）。
 * 命中物种或知识条目时回答方式记为 KB 并写入 answer_reference（引用必指向真实条目）；
 * 主题模板与兜底回答记为 MOCK / FALLBACK，页面据 answer_mode 标注「非模型检索结论」。</p>
 */
@Service
public class ChatServiceImpl implements ChatService {

    /** 主题模板：关键词命中数最多的主题胜出，同分按声明顺序取先者。 */
    private static final class Topic {
        final String code;
        final String[] keywords;
        final String answer;

        Topic(String code, String[] keywords, String answer) {
            this.code = code;
            this.keywords = keywords;
            this.answer = answer;
        }
    }

    private static final List<Topic> TOPICS = Arrays.asList(
            new Topic("IMAGE_AUDIO",
                    new String[]{"识别", "识图", "上传", "图片", "照片", "图像", "影像", "音频", "声音",
                            "知音", "录音", "鸟鸣", "无人机", "计数", "个体比对", "格式", "50mb", "模拟"},
                    "影像采集与识别（平台操作指南）：\n"
                            + "1. 进入「识图知音」，选择植物识别、动物识别、个体比对、无人机目标计数或声音辨识。\n"
                            + "2. 图片支持 JPG/PNG/GIF/BMP，音频支持 WAV/MP3/OGG，单个文件不超过 50MB；服务端还会校验文件头。\n"
                            + "3. 提交后在结果区查看候选物种、分值、个体编号或目标数量，当前为 MOCK 模拟接口，不代表真实模型结论。\n"
                            + "4. 结果可「转为观察」补充日期与生境，也可「请专家复核」，机器候选与专家结论分开保存。"),
            new Topic("OBSERVATION",
                    new String[]{"观察", "记录", "采集", "生境", "经纬度", "坐标", "定位", "gps", "待鉴定",
                            "审核状态", "野外", "样点", "任务采集"},
                    "观察记录（平台操作指南）：\n"
                            + "1. 在「我的观察」或已授权的野外任务里新建记录，填写观察日期、暂定物种、生境与说明。\n"
                            + "2. 物种不确定时选择「待鉴定」，不要为完成任务强填物种。\n"
                            + "3. 位置统一用 WGS84 十进制度：经度 -180~180、纬度 -90~90；现场可用 GPS 定位，也可手工补位并注明原因。\n"
                            + "4. 保存后处于待审核状态，审核通过的记录才会进入物种详情的公开观察列表。"),
            new Topic("PLATFORM",
                    new String[]{"注册", "登录", "收藏", "任务", "社区", "帖子", "专家", "密码", "个人资料",
                            "通知", "发布", "退出", "角色", "权限"},
                    "平台操作（平台操作指南）：\n"
                            + "1. 收藏与取消收藏在物种详情页，登录后可在「我的收藏」查看。\n"
                            + "2. 野外任务在「单位协作 / 任务」中接收与执行，GPS 到达核验在任务详情页。\n"
                            + "3. 社区帖子先存草稿，提交后进入待审核，审核通过才公开；已发布内容修改后需重新审核。\n"
                            + "4. 专家问答默认私密，提问人可主动公开；个人资料与密码在右上角个人中心维护。")
    );

    private static final String FALLBACK_ANSWER =
            "当前内置知识库没有找到与问题直接对应的资料。这不是检索结论，只是范围提示。\n"
                    + "你可以：① 直接说出物种中文名（如「银杏」「喜鹊」）；"
                    + "② 询问平台操作（如「怎么上传音频」「观察记录怎么填」）；"
                    + "③ 需要专业判断时，点击下方「继续请教专家」并补充时间、生境和媒体材料。";

    @Autowired private ChatSessionMapper sessionMapper;
    @Autowired private ChatMessageMapper messageMapper;
    @Autowired private AnswerReferenceMapper referenceMapper;
    @Autowired private BizSpeciesMapper speciesMapper;
    @Autowired private KnowledgeEntityMapper knowledgeEntityMapper;

    @Override
    @Transactional
    public ChatSession createSession(Integer userId, String title) {
        ChatSession session = new ChatSession();
        session.setUserId(userId);
        String value = title == null || title.trim().isEmpty() ? "新会话" : title.trim();
        session.setTitle(value.length() > 80 ? value.substring(0, 80) : value);
        session.setCreatedAt(LocalDateTime.now());
        session.setUpdatedAt(LocalDateTime.now());
        sessionMapper.insert(session);
        return session;
    }

    @Override
    public ChatSession getSession(Integer sessionId) {
        ChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) throw new BusinessException(404, "会话不存在");
        return session;
    }

    @Override
    public List<ChatSession> listByUser(Integer userId) {
        return sessionMapper.selectList(userId, null);
    }

    @Override
    public PageInfo<ChatSession> listSessionsByUser(Integer userId, String keyword, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<ChatSession>(sessionMapper.selectList(userId, keyword));
    }

    @Override
    @Transactional
    public ChatMessage sendMessage(Integer sessionId, String content, String answerMode) {
        ChatSession session = getSession(sessionId);
        if (content == null || content.trim().isEmpty()) {
            throw new BusinessException("问题内容不能为空");
        }
        String question = content.trim();
        if (question.length() > 2000) throw new BusinessException("单次提问不能超过 2000 个字符");

        ChatMessage userMessage = new ChatMessage();
        userMessage.setSessionId(sessionId);
        userMessage.setMsgType("USER");
        userMessage.setContent(question);
        userMessage.setAnswerMode("USER");
        userMessage.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(userMessage);

        if ("新会话".equals(session.getTitle())) {
            session.setTitle(question.length() > 40 ? question.substring(0, 40) : question);
        }
        session.setUpdatedAt(LocalDateTime.now());
        sessionMapper.update(session);

        return answer(sessionId, question);
    }

    private ChatMessage answer(Integer sessionId, String question) {
        String normalized = normalize(question);
        List<AnswerReference> references = new ArrayList<AnswerReference>();

        String content;
        String mode;

        BizSpecies species = findMentionedSpecies(normalized);
        KnowledgeEntity entity = species == null ? findMentionedEntity(normalized) : null;
        Topic topic = species == null && entity == null ? matchTopic(normalized) : null;

        if (species != null) {
            content = "根据平台物种档案，" + species.getCnName()
                    + "（" + nullToDash(species.getLatinName()) + "）的形态特征为："
                    + nullToDash(species.getMorphology()) + "。\n生境：" + nullToDash(species.getHabitat())
                    + "。\n档案简介：" + nullToDash(species.getDescription())
                    + "\n资料来源：" + nullToDash(species.getSource())
                    + "。本回答由知识库字段模板生成，可打开引用档案核对原文。";
            mode = "KB";
            references.add(reference("SPECIES", species.getSpeciesId(), "物种档案：" + species.getCnName()));
        } else if (entity != null) {
            content = "根据平台知识条目「" + entity.getName() + "」：" + nullToDash(entity.getDescription())
                    + "。\n资料来源：" + nullToDash(entity.getSource())
                    + "。本回答由知识条目原文字段生成，可打开知识图谱核对关联物种。";
            mode = "KB";
            references.add(reference("KNOWLEDGE", entity.getEntityId(), "知识条目：" + entity.getName()));
        } else if (topic != null) {
            content = topic.answer;
            mode = "MOCK";
        } else {
            content = FALLBACK_ANSWER;
            mode = "FALLBACK";
        }

        ChatMessage assistant = new ChatMessage();
        assistant.setSessionId(sessionId);
        assistant.setMsgType("ASSISTANT");
        assistant.setContent(content);
        assistant.setAnswerMode(mode);
        assistant.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(assistant);

        for (AnswerReference reference : references) {
            reference.setMsgId(assistant.getMsgId());
            referenceMapper.insert(reference);
        }
        if (!references.isEmpty()) {
            assistant.setReferences(referenceMapper.selectByMsgId(assistant.getMsgId()));
        }
        return assistant;
    }

    private AnswerReference reference(String type, Integer id, String note) {
        AnswerReference reference = new AnswerReference();
        reference.setRefType(type);
        reference.setRefIdValue(id);
        reference.setNote(note);
        return reference;
    }

    /** 关键词匹配：取命中词数最多的主题，同分按 TOPICS 声明顺序。 */
    private Topic matchTopic(String question) {
        Topic best = null;
        int bestScore = 0;
        for (Topic topic : TOPICS) {
            int score = 0;
            for (String keyword : topic.keywords) {
                if (question.contains(keyword)) score++;
            }
            if (score > bestScore) {
                bestScore = score;
                best = topic;
            }
        }
        return best;
    }

    private BizSpecies findMentionedSpecies(String question) {
        List<BizSpecies> speciesList = speciesMapper.selectList(null, null, null, 1);
        for (BizSpecies species : speciesList) {
            if (species.getCnName() != null && question.contains(species.getCnName())) return species;
            String latin = species.getLatinName() == null ? null : species.getLatinName().trim().toLowerCase();
            if (latin != null && !latin.isEmpty()
                    && (question.contains(latin) || question.contains(latin.replace(" ", "")))) {
                return species;
            }
        }
        return null;
    }

    private KnowledgeEntity findMentionedEntity(String question) {
        List<KnowledgeEntity> entities = knowledgeEntityMapper.selectList(null, null);
        if (entities == null) return null;
        for (KnowledgeEntity entity : entities) {
            if (entity.getName() != null && !entity.getName().trim().isEmpty()
                    && question.contains(entity.getName().trim())) return entity;
        }
        return null;
    }

    /** 去空白、全角转半角、转小写，避免「ＧＰＳ」「G P S」这类写法漏匹配。 */
    private String normalize(String question) {
        StringBuilder builder = new StringBuilder(question.length());
        for (char ch : question.toCharArray()) {
            char value = ch;
            if (value >= '！' && value <= '～') value = (char) (value - 0xFEE0);
            if (value == '　') value = ' ';
            if (!Character.isWhitespace(value)) builder.append(Character.toLowerCase(value));
        }
        String text = builder.toString();
        if (text.isEmpty()) return question.toLowerCase();
        return text;
    }

    private String nullToDash(String value) {
        return value == null || value.trim().isEmpty() ? "档案暂未录入" : value;
    }

    @Override
    @Transactional
    public ChatMessage sendMessage(Integer sessionId, Integer userId, String content) {
        ChatSession session = getSession(sessionId);
        if ((session.getUserId() == null || !session.getUserId().equals(userId))) {
            throw new BusinessException(403, "无权向他人会话发送消息");
        }
        return sendMessage(sessionId, content, "AUTO");
    }

    @Override
    public List<ChatMessage> listMessages(Integer sessionId) {
        List<ChatMessage> messages = messageMapper.selectList(sessionId, null);
        for (ChatMessage message : messages) {
            message.setReferences(referenceMapper.selectByMsgId(message.getMsgId()));
        }
        return messages;
    }

    @Override
    public PageInfo<ChatMessage> getMessages(Integer sessionId, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<ChatMessage>(listMessages(sessionId));
    }

    @Override
    @Transactional
    public void deleteSession(Integer sessionId) {
        ChatSession session = getSession(sessionId);
        List<ChatMessage> messages = messageMapper.selectList(sessionId, null);
        for (ChatMessage message : messages) {
            referenceMapper.deleteByMsgId(message.getMsgId());
            messageMapper.deleteById(message.getMsgId());
        }
        sessionMapper.deleteById(session.getSessionId());
    }

    @Override
    @Transactional
    public void deleteSession(Integer sessionId, Integer userId) {
        ChatSession session = getSession(sessionId);
        if ((session.getUserId() == null || !session.getUserId().equals(userId))) {
            throw new BusinessException(403, "无权删除他人会话");
        }
        deleteSession(sessionId);
    }

    @Override
    @Transactional
    public BatchResult deleteSessions(Integer userId, List<Integer> sessionIds) {
        BatchResult result = new BatchResult();
        if (sessionIds == null || sessionIds.isEmpty()) return result;
        for (Integer sessionId : sessionIds) {
            try {
                deleteSession(sessionId, userId);
                result.success();
            } catch (BusinessException e) {
                result.fail(sessionId, e.getMessage());
            }
        }
        return result;
    }
}
