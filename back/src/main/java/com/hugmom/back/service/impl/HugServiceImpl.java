package com.hugmom.back.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.hugmom.back.common.BusinessException;
import com.hugmom.back.common.ResultCode;
import com.hugmom.back.entity.FamilyMember;
import com.hugmom.back.entity.HugRecord;
import com.hugmom.back.mapper.FamilyMemberMapper;
import com.hugmom.back.mapper.HugRecordMapper;
import com.hugmom.back.service.EchoService;
import com.hugmom.back.service.HugService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 拥抱服务实现类
 * 
 * @author HugMom Team
 */
@Slf4j
@Service
public class HugServiceImpl implements HugService {

    private static final Set<String> VALID_EMOTIONS = Arrays.stream(
            new String[]{"思念", "感恩", "愧疚", "祝福"}
    ).collect(Collectors.toSet());

    private static final int MAX_VOICE_DURATION = 30;

    @Autowired
    private HugRecordMapper hugRecordMapper;

    @Autowired
    private FamilyMemberMapper familyMemberMapper;

    @Autowired
    private EchoService echoService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HugRecord sendHug(String userId, String memberId, Integer duration, String timestamp,
                              String emotion, String locationCity, String voiceUrl, Integer voiceDuration) {
        // 伦理守护：验证成员状态
        FamilyMember member = familyMemberMapper.selectByMemberId(memberId);
        if (member == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "家庭成员不存在");
        }
        
        // 伦理阻断：已故亲人不可拥抱
        if ("deceased".equals(member.getStatus())) {
            throw new BusinessException(ResultCode.ETHICS_DECEASED_NO_HUG);
        }

        // 校验情绪标签
        if (StrUtil.isNotBlank(emotion)) {
            if (!VALID_EMOTIONS.contains(emotion)) {
                throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "无效的情绪标签，可选值：思念/感恩/愧疚/祝福");
            }
        }

        // 校验语音时长
        if (voiceDuration != null && voiceDuration > MAX_VOICE_DURATION) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "语音时长不能超过30秒");
        }
        
        // 创建拥抱记录
        HugRecord record = new HugRecord();
        record.setHugId("hug_" + DateUtil.format(DateUtil.date(), "yyyyMMdd") + "_" + IdUtil.randomUUID().substring(0, 8));
        record.setUserId(userId);
        record.setMemberId(memberId);
        record.setDuration(duration);
        record.setEmotion(emotion);
        record.setLocationCity(locationCity);
        record.setVoiceUrl(voiceUrl);
        record.setVoiceDuration(voiceDuration);
        
        // 解析时间戳
        try {
            LocalDateTime dt = LocalDateTime.parse(timestamp, DateTimeFormatter.ISO_DATE_TIME);
            record.setTimestamp(dt);
        } catch (Exception e) {
            record.setTimestamp(LocalDateTime.now());
        }
        
        hugRecordMapper.insert(record);
        
        // 更新成员的最后拥抱时间
        familyMemberMapper.updateLastHugTime(memberId);
        
        // 爱的回响：记录公益贡献
        try {
            echoService.recordHugContribution(userId);
            log.info("公益贡献记录成功: userId={}", userId);
        } catch (Exception e) {
            log.error("公益贡献记录失败", e);
            // 不影响主流程，继续执行
        }
        
        log.info("拥抱记录成功: hugId={}, memberId={}, duration={}, emotion={}, locationCity={}", 
                record.getHugId(), memberId, duration, emotion, locationCity);
        return record;
    }

    @Override
    public List<HugRecord> getHugHistory(String memberId) {
        return hugRecordMapper.selectByMemberId(memberId);
    }

    @Override
    public Map<String, Object> getHugStats(String memberId) {
        return hugRecordMapper.selectStatsByMemberId(memberId);
    }
}
