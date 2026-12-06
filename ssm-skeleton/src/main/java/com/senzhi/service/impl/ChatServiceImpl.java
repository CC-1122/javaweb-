package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.AnswerReference;
import com.senzhi.entity.BizSpecies;
import com.senzhi.entity.ChatMessage;
import com.senzhi.entity.ChatSession;
import com.senzhi.mapper.AnswerReferenceMapper;
import com.senzhi.mapper.BizSpeciesMapper;
import com.senzhi.mapper.ChatMessageMapper;
import com.senzhi.mapper.ChatSessionMapper;
import com.senzhi.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** 可验证的知识库问答：命中真实物种时引用档案，其余回答明确标注为模板。 */
@Service
public class ChatServiceImpl implements ChatService {

    @Autowired private ChatSessionMapper sessionMapper;
    @Autowired private ChatMessageMapper messageMapper;
    @Autowired private AnswerReferenceMapper referenceMapper;
    @Autowired private BizSpeciesMapper speciesMapper;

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
        return sessionMapper.selectList(userId);
    }

    @Override
    public PageInfo<ChatSession> listSessionsByUser(Integer userId, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<ChatSession>(sessionMapper.selectList(userId));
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
        BizSpecies species = findMentionedSpecies(question);
        String content;
        String mode;
        if (species != null) {
            content = "根据平台物种档案，" + species.getCnName()
                    + "（" + nullToDash(species.getLatinName()) + "）的形态特征为："
                    + nullToDash(species.getMorphology()) + "。\n生境：" + nullToDash(species.getHabitat())
                    + "。\n档案简介：" + nullToDash(species.getDescription())
                    + "\n资料来源：" + nullToDash(species.getSource())
                    + "。本回答由知识库字段模板生成，可打开引用档案核对原文。";
            mode = "KB";
        } else if (containsAny(question, "观察", "记录", "采集")) {
            content = "平台操作指南（模板回答）：\n1. 在“我的观察”或已授权的野外任务中新建记录。\n"
                    + "2. 填写观察日期、暂定物种、生境和说明；不确定物种时请选择“待鉴定”。\n"
                    + "3. 位置使用 WGS84 十进制度，手机现场采集可调用 GPS，也可手工补位并注明原因。\n"
                    + "4. 保存后仍可查看审核状态；需要专业判断时可申请专家复核。";
            mode = "MOCK";
        } else if (containsAny(question, "识别", "上传", "图片", "音频", "知音")) {
            content = "平台操作指南（模板回答）：进入“识图知音”，先选择植物、动物、个体比对、无人机计数或声音辨识，"
                    + "再上传对应文件。图片支持 JPG/PNG/GIF/BMP，音频支持 WAV/MP3/OGG，单个文件不超过 50MB。"
                    + "当前结果为可重复验证的模拟结果，不代表真实模型结论；提交观察前请核对物种和位置。";
            mode = "MOCK";
        } else if (containsAny(question, "收藏", "任务", "社区", "专家", "密码")) {
            content = "平台操作指南（模板回答）：收藏和取消收藏位于物种详情；野外任务在单位协作模块；"
                    + "社区草稿须提交审核后公开；专家问答默认私密，可由提问人主动公开；"
                    + "个人资料与密码在右上角个人中心维护。若需具体物种资料，请直接告诉我物种中文名。";
            mode = "MOCK";
        } else {
            content = "当前内置知识库没有找到与问题直接对应的资料。本回答是范围提示，不是检索结论。"
                    + "你可以输入物种中文名，或询问“如何提交观察记录”“如何上传音频”。"
                    + "若问题需要专业判断，请点击下方“转交专家”，并补充观察时间、生境和媒体材料。";
            mode = "MOCK";
        }

        ChatMessage assistant = new ChatMessage();
        assistant.setSessionId(sessionId);
        assistant.setMsgType("ASSISTANT");
        assistant.setContent(content);
        assistant.setAnswerMode(mode);
        assistant.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(assistant);

        if (species != null) {
            AnswerReference reference = new AnswerReference();
            reference.setMsgId(assistant.getMsgId());
            reference.setRefType("SPECIES");
            reference.setRefIdValue(species.getSpeciesId());
            reference.setNote("物种档案：" + species.getCnName());
            referenceMapper.insert(reference);
            assistant.setReferences(referenceMapper.selectByMsgId(assistant.getMsgId()));
        }
        return assistant;
    }

    private BizSpecies findMentionedSpecies(String question) {
        List<BizSpecies> speciesList = speciesMapper.selectList(null, null, null, 1);
        for (BizSpecies species : speciesList) {
            if (species.getCnName() != null && question.contains(species.getCnName())) return species;
            if (species.getLatinName() != null && question.toLowerCase()
                    .contains(species.getLatinName().toLowerCase())) return species;
        }
        return null;
    }

    private boolean containsAny(String value, String... words) {
        for (String word : words) if (value.contains(word)) return true;
        return false;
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
}
