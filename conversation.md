# 对话记录 - 拥抱功能扩展开发

## 日期
2026-06-07

## 需求
在现有 `POST /api/hug/send` 基础上扩展：
1. 新增拥抱时可选情绪标签（思念/感恩/愧疚/祝福）
2. GPS 位置记录（需脱敏至城市级）
3. 拥抱时长计时（已存在，保持兼容）
4. 支持附加一条30秒内的语音片段
5. `hm_hug_record` 表需兼容旧数据，老记录字段留空即可

## 修改文件清单

### 1. [schema.sql](file:///home/jiangyong/ws/bytedance/solo0601/JY-057/JY-057-8/back/database/schema.sql)
为 `hm_hug_record` 表新增字段：
- `location_city VARCHAR(64) DEFAULT NULL` - 城市位置（脱敏后的GPS位置）
- `voice_url VARCHAR(500) DEFAULT NULL` - 语音文件URL
- `voice_duration INT(11) DEFAULT NULL` - 语音时长（秒）

### 2. [HugRecord.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-057/JY-057-8/back/src/main/java/com/hugmom/back/entity/HugRecord.java)
新增实体字段：
- `locationCity` - 城市位置
- `voiceUrl` - 语音文件URL
- `voiceDuration` - 语音时长（秒）

### 3. [HugRecordMapper.xml](file:///home/jiangyong/ws/bytedance/solo0601/JY-057/JY-057-8/back/src/main/resources/mapper/HugRecordMapper.xml)
- 更新 `BaseResultMap` 添加新字段映射
- 更新 `Base_Column_List` 添加新字段
- 更新 `insert` SQL 语句支持新字段

### 4. [HugService.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-057/JY-057-8/back/src/main/java/com/hugmom/back/service/HugService.java)
扩展 `sendHug` 方法签名，新增参数：
- `emotion` - 情绪标签
- `locationCity` - 城市位置
- `voiceUrl` - 语音URL
- `voiceDuration` - 语音时长

### 5. [HugServiceImpl.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-057/JY-057-8/back/src/main/java/com/hugmom/back/service/impl/HugServiceImpl.java)
- 添加有效情绪标签常量集合（思念/感恩/愧疚/祝福）
- 添加语音最大时长常量（30秒）
- 实现情绪标签校验逻辑
- 实现语音时长校验逻辑
- 将新字段设置到 HugRecord 实体中

### 6. [HugController.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-057/JY-057-8/back/src/main/java/com/hugmom/back/controller/HugController.java)
从请求参数中提取新字段并传递给服务层。

## 接口调用示例

### 扩展后的请求体：
```json
{
  "memberId": "member_001",
  "duration": 5000,
  "timestamp": "2026-06-07T12:00:00",
  "emotion": "思念",
  "locationCity": "北京市",
  "voiceUrl": "https://example.com/voice/xxx.mp3",
  "voiceDuration": 15
}
```

### 兼容性说明：
- 所有新增字段均为可选
- 旧的请求体格式依然可以正常使用
- 数据库中旧记录的新字段会保持 NULL

## 验证结果
✅ 代码编译成功，无任何错误
