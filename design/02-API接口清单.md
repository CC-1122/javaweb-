# =====================================================================
# 森知平台 API 设计文档
# 统一前缀: /api/xxx   （JSON 接口，供 JSP 和移动端 H5 使用）
# 统一返回: Result<T> { code, msg, data }
# =====================================================================

# =====================================================
# 1. 认证 / 权限（组长负责）
# =====================================================

POST /api/auth/login
  参数: username, password
  返回: { userId, username, realName, roles: [{roleCode, roleName}], avatarUrl }
  说明: 登录成功后后端写入 Session，前端不存敏感信息；BCrypt 校验密码

POST /api/auth/register
  参数: username, password, realName, email
  返回: 注册成功自动登录

POST /api/auth/logout

GET  /api/auth/me
  返回: 当前登录用户基本信息 + 角色列表（JSP 页面右上方显示用）

POST /api/auth/change-password
  参数: oldPassword, newPassword

GET  /api/auth/roles-by-user?userId=

# =====================================================
# 2. 首页 / 概览（组长负责 C: 超级管理员概览）
# =====================================================

GET  /api/overview/summary     # 超级管理员
  返回: {
    speciesTotal, animalCount, plantCount,
    observationTotal, sampleTotal,
    workAreaCount, projectCount, taskTotal, taskStatusCounts: {toStart, inProgress...},
    expertQuestionPending, communityPending, userCount, orgCount,
    statsTime
  }

GET  /api/overview/geo
  参数: ?type=species|observation&unitId=&areaId=&startDate=&endDate=
  返回: [{ lng, lat, count, label }]

GET  /api/overview/task-progress      # 按单位/状态统计
GET  /api/overview/sample-by-species   # 物种样本数统计
GET  /api/overview/org-comparison      # 单位数据对比

# =====================================================
# 3. 统一列表 / 批量删除规范（组长负责 D）
# =====================================================

# 所有列表接口统一参数：
#   pageNum, pageSize(默认10), keyword, orderBy, 业务筛选字段
# 所有列表接口统一返回：
#   Result<PageResult<T>> { code, msg, data: { total, pageNum, pageSize, pages, list } }

POST /api/common/batch-delete
  参数: { targetType: "USER"|"SPECIES"|"TASK", ids: [1,2,3] }
  返回: { successCount, failedItems: [{ id, reason }] }
  说明: 事务内逐项校验权限/状态/关联约束，有历史关联的用逻辑删除

POST /api/common/batch-change-status
  参数: { targetType, ids:[], newStatus, reason }

# =====================================================
# 4. 物种图鉴 + 生物分类（组员1 负责 F/G/H）
# =====================================================

# ---- 生物分类树 ----
GET  /api/taxon/tree?category=ANIMAL|PLANT      # 全量树，前端懒加载子节点
GET  /api/taxon/children?parentId=&category=     # 懒加载
GET  /api/taxon/search?keyword=                  # 中文名/学名模糊匹配，返回所有匹配节点路径

# ---- 物种 ----
GET  /api/species/list
  参数: pageNum, pageSize, keyword, category(ANIMAL/PLANT), taxonId, auditStatus
GET  /api/species/{speciesId}                    # 物种详情
GET  /api/species/{speciesId}/samples            # 该物种的图像/音频样本
GET  /api/species/{speciesId}/knowledge          # 知识关系图节点
POST /api/species                                # 新增（专家/管理员）
PUT  /api/species/{speciesId}                    # 更新（专家提交修改建议，须审核）
DELETE /api/species/{speciesId}                  # 逻辑删除（有样本禁止）

# ---- 收藏 ----
GET  /api/favorite/my                            # 当前用户收藏列表
POST /api/favorite                               # { speciesId }
DELETE /api/favorite/{speciesId}

# ---- 知识实体 / 关系 ----
GET  /api/knowledge/entities?type=HABITAT|FOOD|...
GET  /api/knowledge/relations?subjectId=&subjectType=
POST /api/knowledge/relation
DELETE /api/knowledge/relation/{id}

# ---- 物种样本 ----
GET  /api/sample/list                            # 通用查询
GET  /api/sample/{sampleId}
POST /api/sample/upload          (multipart + speciesId)
POST /api/sample/batch-assign     # 批量关联物种
DELETE /api/sample/{id}
POST /api/sample/batch-delete

# =====================================================
# 5. 识图、知音（2 号）与知道问答（4 号）
# ---- 识图、知音与公共附件 ----
POST /api/file/upload                       multipart: file，返回 data=fileId
GET  /api/file/{fileId}/content             上传者、授权管理者、受理专家或获准查看该样本的用户
POST /api/identify/submit                   表单: mediaType, subType, fileId（本人上传）
     IMAGE: PLANT / ANIMAL / INDIVIDUAL / DRONE_COUNT，AUDIO: BIRD_VOICE
     data: {task, results, note}。个体编号为 individualId，计数与归一化矩形框在 annotJson 中。
GET  /api/identify/list?pageNum=1&pageSize=10&mediaType=IMAGE&status=SUCCESS
     status=ARCHIVED 查询本人已归档记录
GET  /api/identify/task/{taskId}            data: {task, results, reviews}
POST /api/identify/task/{taskId}/retry      同一失败任务重试
POST /api/identify/task/{taskId}/resubmit   同一附件重新建任务
POST /api/identify/convert-observation      resultId, obsDate, lng, lat, habitat, description；返回 obsId
POST /api/identify/result/{resultId}/request-verification   background，复核机器结果
POST /api/identify/result/{resultId}/question               background，原附件关联私密专家问题，返回 qId
POST /api/identify/task/batch-delete        表单 ids 可重复，逐条归档并报告失败原因
DELETE /api/identify/task/{taskId}          归档单条历史

# ---- 知道问答 ----
POST /api/chat/session             # 创建会话（可带初始消息）
GET  /api/chat/session/my
GET  /api/chat/session/{sessionId}            # 含消息列表
DELETE /api/chat/session/{sessionId}
POST /api/chat/session/{sessionId}/message    # 发送消息
  返回: { msgId, reply, references: [{ refType, refId, note }] }

POST /api/chat/{msgId}/to-expert              # 转接专家
  参数: { expertId, background }
  返回: { questionNo }

# =====================================================
# 6. 专家模块（组员3 负责 L/M/N）
# =====================================================

# ---- 专家认证 ----
GET  /api/expert/my-profile          # 当前用户的专家认证（申请后用）
POST /api/expert/apply               # 提交申请 { fieldDirection, bio, certFileId }
PUT  /api/expert/{id}/audit          # 管理员审核 { auditStatus: 1通过 2驳回, auditComment }

# ---- 专家问题 ----
GET  /api/expert/question/list       # 分派给我的待处理/进行中
GET  /api/expert/question/{qId}
POST /api/expert/question/{qId}/accept          # 接收
POST /api/expert/question/{qId}/reject          # 拒绝 { reason }
POST /api/expert/question/{qId}/reply           # 答复 { content }
POST /api/expert/question/{qId}/need-supply     # 要求补充 { content }
POST /api/expert/question/{qId}/close           # 关闭
GET  /api/expert/question/my-submitted          # 我提交的

# ---- 专家复核工作台 ----
GET  /api/expert/verification/pending            # 待复核的识别/观察列表
GET  /api/expert/verification/{verifyId}
POST /api/expert/verification
  参数: { targetType, targetId, conclusion: CONFIRM|NEED_MORE|UNCERTAIN, opinion }

# =====================================================
# 7. 社区（组员4 负责 O/P/Q）
# =====================================================

GET  /api/community/post/list
GET  /api/community/post/{postId}
POST /api/community/post
PUT  /api/community/post/{postId}                # 编辑已发布 -> 重新审核
DELETE /api/community/post/{postId}              # 只可删草稿/自己的
POST /api/community/post/{postId}/submit         # 草稿 -> 待审核

POST /api/community/post/{postId}/audit          # 管理员 { auditStatus, auditComment }
POST /api/community/post/{postId}/publish        # 通过
POST /api/community/post/{postId}/offline        # 下架

POST /api/community/post/{postId}/comment        # 评论
DELETE /api/community/comment/{commentId}

POST /api/community/post/{postId}/like           # 点赞（唯一）
DELETE /api/community/post/{postId}/like         # 取消点赞

POST /api/community/report                       # 举报

# ---- 通知 ----
GET  /api/notification/my?pageNum
GET  /api/notification/unread-count
POST /api/notification/{id}/read                 # 标记已读
POST /api/notification/read-all

# =====================================================
# 8. 单位 + 作业区（组员5 负责 R/S/T）
# =====================================================

GET  /api/org/list                               # 管理员看所有
GET  /api/org/{orgId}/members                    # 本单位成员
POST /api/org                                    # 创建单位（管理员）
POST /api/org/{orgId}/member                     # 管理员添加成员
DELETE /api/org/member/{id}

# ---- 作业区 ----
GET  /api/area/list?orgId=&keyword=
GET  /api/area/{areaId}
POST /api/area
PUT  /api/area/{areaId}
POST /api/area/{areaId}/deactivate
DELETE /api/area/{areaId}                        # 有任务禁止物理删

# ---- 分区 ----
GET  /api/area/{areaId}/subareas
POST /api/area/{areaId}/subarea
PUT  /api/subarea/{subAreaId}
DELETE /api/subarea/{subAreaId}

# ---- 经纬度工具 ----
POST /api/area/validate-coord                    # 校验经纬度范围
POST /api/area/validate-boundary                 # 校验多边形自交等

# =====================================================
# 9. 任务 + 现场采集 + 验收（组员6 负责 U/V/W/X）
# =====================================================

# ---- 项目 ----
GET  /api/project/list?orgId=
POST /api/project

# ---- 任务 ----
GET  /api/task/list?pageNum&pageSize&orgId&areaId&executorId&status
GET  /api/task/{taskId}
POST /api/task                      # 创建（DRAFT）
PUT  /api/task/{taskId}             # 草稿可改
POST /api/task/{taskId}/publish     # 发布 -> TO_ACCEPT
POST /api/task/{taskId}/accept      # 执行人接收 -> TO_START
POST /api/task/{taskId}/start       # -> IN_PROGRESS
POST /api/task/{taskId}/submit      # -> TO_ACCEPTANCE
POST /api/task/{taskId}/cancel      # -> CANCELLED { cancelReason }

# ---- 计划样点 ----
GET  /api/task/{taskId}/sites
POST /api/task/{taskId}/site
PUT  /api/site/{siteId}
POST /api/task/{taskId}/sites/batch-update

# ---- 现场 ----
POST /api/task/{taskId}/check-gps   # 核验 GPS 坐标是否在范围内
  参数: { lng, lat, siteId? }
  返回: { inArea, inSite, distanceM, precisionOk }

GET  /api/observation/list?taskId=&observerId=&status=
GET  /api/observation/{obsId}
POST /api/observation
PUT  /api/observation/{obsId}
POST /api/observation/{obsId}/submit

# ---- 无人机（加分项骨架） ----
POST /api/task/{taskId}/drone-plan
POST /api/task/{taskId}/flight
GET  /api/task/{taskId}/flights

# ---- 验收 ----
GET  /api/task/{taskId}/acceptance-detail   # 计划 vs 实际对照
POST /api/task/{taskId}/accept              # -> COMPLETED
POST /api/task/{taskId}/reject              # -> NEED_FIX { reason }

# ---- 统计导出 ----
POST /api/export/task                        # 导出任务 CSV/Excel
POST /api/export/observation                 # 导出观察
POST /api/export/sample                      # 导出样本
POST /api/export/area                        # 导出区域
