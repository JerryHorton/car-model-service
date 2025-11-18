### 工时模块 REST API 文档（V1）

- **接口前缀**: `/api/v1/workhour/`
- **本地基地址（示例）**: `http://localhost:8091`
- **跨域**: 已开启
- **版本**: v1
- **作者**: Jerry Hotton
- **最后更新**: 2025-09-25

---

## 1. 认证与上下文

所有接口均需在请求头中携带用户上下文，服务端通过过滤器注入当前用户与会话信息。

- 必填请求头
  - `x-user-name` (String): 当前用户名
- 建议/条件必填请求头
  - `x-session-id` (Long): 会话ID。编辑类接口强依赖；可通过`/api/v1/lock/allocate_session`获取。前端应在用户登录后缓存此值。

说明：服务端会从这两个请求头中解析用户信息，部分接口（如更新）还要求在请求体中显式传入 `sessionId` 字段，需与请求头中的 `x-session-id` 一致。

---

## 2. 统一响应格式

除二进制下载接口外，均采用统一包装：

```json
{
  "code": "0000",
  "info": "成功",
  "data": {}
}
```

- **code**: 业务状态码。`0000` 表示成功；非 `0000` 为业务错误
- **info**: 人类可读的信息
- **data**: 业务数据载体（对象/数组/基础类型）

> 下载模板接口返回二进制文件（带 `Content-Disposition: attachment`），失败时可能返回 500。

---

## 3. 错误码（节选）

| code | info |
|------|------|
| 0000 | 成功 |
| 0001 | 未知失败 |
| 0002 | 非法参数 |
| ERR_BIZ_101 | 工时代码已存在 |
| ERR_BIZ_102 | 工时不存在 |
| ERR_BIZ_103 | 父工时不存在 |
| ERR_BIZ_104 | 父工时必须为主工时 |
| ERR_BIZ_105 | 主工时有子工时时不能删除 |
| ERR_BIZ_202 | 模板不存在 |
| ERR_BIZ_203 | 模板读取失败 |

失败响应示例：
```json
{
  "code": "ERR_BIZ_101",
  "info": "工时代码已存在",
  "data": null
}
```

---

## 4. 数据模型

### 4.1 WorkHourVO（工时）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 工时ID |
| parentId | Long | 父工时ID（主工时为空） |
| code | String | 工时代码（唯一） |
| description | String | 工时描述 |
| standardHours | Decimal | 标准工时（小时），如 1.50 |
| type | String | 类型：`MAIN`（主工时）/`SUB`（子工时） |
| typeDescription | String | 类型描述 |
| stepOrder | Integer | 步骤顺序（子工时必有） |
| status | String | 状态：`ENABLED`/`DISABLED`/`DELETED` |
| creator | String | 创建人 |
| isMainWorkHour | Boolean | 是否主工时 |
| isSubWorkHour | Boolean | 是否子工时 |

### 4.2 WorkHourTreeVO（工时树）

| 字段 | 类型 | 说明 |
|------|------|------|
| workHourVO | WorkHourVO | 当前节点工时 |
| children | List<WorkHourVO> | 子节点列表 |

### 4.3 WorkHourBatchUploadResultVO（批量上传结果）

| 字段 | 类型 | 说明 |
|------|------|------|
| rowNumber | Integer | Excel 行号（从1开始） |
| code | String | 工时代码 |
| description | String | 工时描述 |
| standardHours | String | 标准工时文本 |
| stepOrder | String | 步骤顺序文本 |
| success | Boolean | 是否成功 |
| errorMessage | String | 失败原因 |
| workHourId | Long | 成功创建的工时ID |

### 4.4 WorkHourCreateRequestDTO（创建请求体）

### 4.5 WorkHourDraftVO（工时草稿）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 草稿ID（用于删除草稿） |
| workHourVO | WorkHourVO | 草稿对应的工时视图（含 code/type/description 等） |

| 字段 | 必填 | 类型 | 规则 |
|------|------|------|------|
| code | 是 | String | 非空、唯一 |
| description | 否 | String |  |
| standardHours | 否 | Decimal | ≥0，最多两位小数 |
| type | 是 | String | `MAIN`/`SUB` |
| parentId | 仅子工时必填 | Long | `type=SUB` 时必填 |
| stepOrder | 仅子工时必填 | Integer | `type=SUB` 时必填，>0 |
| creator | 是 | String | 非空 |

### 4.5 WorkHourUpdateRequestDTO（更新请求体）

| 字段 | 必填 | 类型 | 规则 |
|------|------|------|------|
| workHourId | 是 | Long | 待更新的工时ID |
| code | 是 | String | 非空（唯一性由后端校验） |
| description | 否 | String |  |
| standardHours | 是 | Decimal | ≥0，最多两位小数 |
| stepOrder | 否 | Integer | 子工时可更新 |


### 4.6 AcquireResultVO（获取编辑锁返回体）

| 字段 | 类型 | 说明 |
|------|------|------|
| success | Boolean | 是否成功；true 表示加锁成功，false 表示失败（已被他人占用） |
| sessionId | Long | 当前请求使用的会话ID（用于链路对齐显示） |
| lockHolder | String | 锁持有者的用户名（当 success=false 时返回） |
| lockedHolderDisplayName | String | 锁持有者显示名（当 success=false 时返回） |
| expireTime | String(datetime) | 锁过期时间（当 success=false 时返回），ISO 日期时间格式 |

成功示例：
```json
{
  "code": "0000",
  "info": "成功",
  "data": {
    "success": true,
    "sessionId": 10001,
    "lockHolder": null,
    "lockedHolderDisplayName": null,
    "expireTime": null
  }
}
```

失败示例（有人正在编辑）：
```json
{
  "code": "0000",
  "info": "成功",
  "data": {
    "success": false,
    "sessionId": 10002,
    "lockHolder": "bob",
    "lockedHolderDisplayName": "Bob 张",
    "expireTime": "2025-09-25T15:30:00"
  }
}
```

---

## 5. 接口清单

> 统一前缀：`/api/v1/workhour/`

### 5.1 创建主工时

- 方法: `POST`
- URL: `/create_main`
- Headers:
  - `x-user-name`: 必填
  - `x-session-id`: 建议携带
- Content-Type: `application/json`
- 请求体：`WorkHourCreateRequestDTO`（`type=MAIN`）
- 响应：`Response<WorkHourVO>`

请求示例：
```bash
curl -X POST 'http://localhost:8091/api/v1/workhour/create_main' \
  -H 'Content-Type: application/json' \
  -H 'x-user-name: alice' \
  -H 'x-session-id: 10001' \
  -d '{
    "code": "WH-001",
    "description": "发动机拆装",
    "standardHours": 3.5,
    "type": "MAIN",
    "creator": "alice"
  }'
```

成功响应：
```json
{
  "code": "0000",
  "info": "成功",
  "data": {
    "id": 101,
    "parentId": null,
    "code": "WH-001",
    "description": "发动机拆装",
    "standardHours": 3.5,
    "type": "MAIN",
    "typeDescription": "主工时",
    "stepOrder": null,
    "status": "ENABLED",
    "creator": "alice",
    "isMainWorkHour": true,
    "isSubWorkHour": false
  }
}
```

---

### 5.2 创建子工时

- 方法: `POST`
- URL: `/create_sub`
- Headers:
  - `x-user-name`: 必填
  - `x-session-id`: 建议携带（推荐先对父ID获取编辑锁）
- Content-Type: `application/json`
- 请求体：`WorkHourCreateRequestDTO`（`type=SUB`，且需 `parentId`、`stepOrder`）
- 响应：`Response<WorkHourVO>`

前置建议：
1) 调用 `/api/v1/lock/acquire_edit_lock` 获取编辑锁（`bizKey=parentId`）
2) 锁成功后调用本接口；完成后释放锁 `/api/v1/lock/release_edit_lock`（`bizKey=parentId`）

请求示例：
```bash
curl -X POST 'http://localhost:8091/api/v1/workhour/create_sub' \
  -H 'Content-Type: application/json' \
  -H 'x-user-name: alice' \
  -H 'x-session-id: 10001' \
  -d '{
    "code": "WH-001-01",
    "description": "拆上盖",
    "standardHours": 0.8,
    "type": "SUB",
    "parentId": 101,
    "stepOrder": 1,
    "creator": "alice"
  }'
```

成功响应：略（同 5.1 的 `WorkHourVO` 格式，`parentId`/`stepOrder` 有值，`type=SUB`）。

业务规则：
- `parentId` 对应的父工时必须是 `MAIN` 类型，否则返回 `ERR_BIZ_104`
- `stepOrder` > 0，且同一父工时下建议不重复
- `code` 全局唯一，重复时返回 `ERR_BIZ_101`

错误示例（父工时不存在）：
```json
{ "code": "ERR_BIZ_103", "info": "父工时不存在", "data": null }
```

---

### 5.3 批量上传子工时

- 方法: `POST`
- URL: `/batch_upload_sub`
- Headers:
  - `x-user-name`: 必填
- Content-Type: `multipart/form-data`
- 表单字段：
  - `file`: File(.xlsx/.xls) 必填，≤ 5MB
  - `parentId`: Long 必填
  - `creator`: String 必填
- 响应：`Response<List<WorkHourBatchUploadResultVO>>`

请求示例：
```bash
curl -X POST 'http://localhost:8091/api/v1/workhour/batch_upload_sub' \
  -H 'x-user-name: alice' \
  -F 'file=@/path/to/sub-hours.xlsx' \
  -F 'parentId=101' \
  -F 'creator=alice'
```

成功响应（节选）：
```json
{
  "code": "0000",
  "info": "成功",
  "data": [
    {
      "rowNumber": 2,
      "code": "WH-001-01",
      "description": "拆上盖",
      "standardHours": "0.80",
      "stepOrder": "1",
      "success": true,
      "errorMessage": null,
      "workHourId": 201
    },
    {
      "rowNumber": 3,
      "code": "WH-001-02",
      "description": "拧螺栓",
      "standardHours": "0.50",
      "stepOrder": "2",
      "success": false,
      "errorMessage": "工时代码已存在",
      "workHourId": null
    }
  ]
}
```

---

### 5.4 上传工时批量上传模板

- 方法: `POST`
- URL: `/upload_template`
- Headers:
  - `x-user-name`: 必填
- Content-Type: `multipart/form-data`
- 表单字段：
  - `file`: File(.xlsx/.xls) 必填
- 响应：`Response<String>`（上传结果信息）

---

### 5.5 下载工时批量上传模板

- 方法: `GET`
- URL: `/download_template`
- Headers:
  - `x-user-name`: 必填
- 响应：二进制文件（`Content-Type: application/octet-stream`，`Content-Disposition: attachment`）

请求示例：
```bash
curl -X GET 'http://localhost:8091/api/v1/workhour/download_template' \
  -H 'x-user-name: alice' -OJ
```

失败：服务端可能返回 `500`。

---

### 5.6 获取模板信息

- 方法: `GET`
- URL: `/template_info`
- Headers:
  - `x-user-name`: 必填
- 响应：`Response<String>`（例如模板版本、字段说明等）

---

### 5.7 更新工时

- 方法: `POST`
- URL: `/update`
- Headers:
  - `x-user-name`: 必填
  - `x-session-id`: 必填
- Content-Type: `application/json`
- 请求体：`WorkHourUpdateRequestDTO`
- 响应：`Response<WorkHourVO>`

业务规则：
- 需先通过 `acquire_edit_lock` 成功获取当前 `workHourId` 的锁
- `x-session-id` 必须在请求头中携带
- `code` 不允许与其他工时重复（主/子皆然）
- 子工时可更新 `stepOrder`，主工时 `stepOrder` 应为 `null`

前置建议：对 `workHourId` 获取编辑锁（`/api/v1/lock/acquire_edit_lock`，`bizKey=workHourId`），更新完成后释放。

请求示例：
```bash
curl -X POST 'http://localhost:8091/api/v1/workhour/update' \
  -H 'Content-Type: application/json' \
  -H 'x-user-name: alice' \
  -H 'x-session-id: 10001' \
  -d '{
    "workHourId": 201,
    "code": "WH-001-01",
    "description": "拆上盖（加注释）",
    "standardHours": 0.9,
    "stepOrder": 1
  }'
```

错误示例（会话不一致/缺失）：
```json
{ "code": "0002", "info": "非法参数", "data": null }
```

---

### 5.8 查询所有主工时

说明：接口已升级为分页与条件查询。方法改为 `POST`，名称语义为“查询主工时（分页）”。

- 方法: `POST`
- URL: `/query_main`
- Headers:
  - `x-user-name`: 必填
- Content-Type: `application/json`
- 请求体：WorkHourQueryRequestDTO
  - `pageNo: Integer` 页码（≥1，默认1）
  - `pageSize: Integer` 每页条数（≥1，默认10）
  - `codeKeyword: String` 工时代码关键字（模糊匹配，选填）
  - `status: String` 状态过滤（ENABLED/DISABLED，选填）
- 响应：`Response<WorkHourBasePageVO>`
  - `workHours: WorkHourVO[]` 当前页数据
  - `total: Long` 总记录数
  - `pageNo: Integer` 当前页码
  - `pageSize: Integer` 每页大小
  - `totalPages: Integer` 总页数

请求示例：
```bash
curl -X POST 'http://localhost:8091/api/v1/workhour/query_main' \
  -H 'Content-Type: application/json' \
  -H 'x-user-name: alice' \
  -d '{
    "pageNo": 1,
    "pageSize": 10,
    "codeKeyword": "WH-00",
    "status": "ENABLED"
  }'
```

成功响应示例（节选）：
```json
{
  "code": "0000",
  "info": "成功",
  "data": {
    "workHours": [ { "id": 101, "code": "WH-001", "type": "MAIN" } ],
    "total": 37,
    "pageNo": 1,
    "pageSize": 10,
    "totalPages": 4
  }
}
```

---

### 5.9 根据父ID查询子工时

- 方法: `GET`
- URL: `/query_sub`
- Headers:
  - `x-user-name`: 必填
- Query：
  - `parentId`: Long 必填
- 响应：`Response<List<WorkHourVO>>`

请求示例：
```bash
curl -X GET 'http://localhost:8091/api/v1/workhour/query_sub?parentId=101' \
  -H 'x-user-name: alice'
```

---

### 5.10 查询工时树

- 方法: `GET`
- URL: `/query_tree`
- Headers:
  - `x-user-name`: 必填
- Query：
  - `workHourId`: Long 必填
- 响应：`Response<WorkHourTreeVO>`

请求示例：
```bash
curl -X GET 'http://localhost:8091/api/v1/workhour/query_tree?workHourId=101' \
  -H 'x-user-name: alice'
```

---

### 5.11 查询工时详情

- 方法: `GET`
- URL: `/detail`
- Headers:
  - `x-user-name`: 必填
- Query：
  - `workHourId`: Long 必填
- 响应：`Response<WorkHourVO>`（已合并草稿视图）

请求示例：
```bash
curl -X GET 'http://localhost:8091/api/v1/workhour/detail?workHourId=201' \
  -H 'x-user-name: alice'
```

---

### 5.12 查询工时草稿

- 方法: `GET`
- URL: `/query_draft`
- Headers:
  - `x-user-name`: 必填
  - `x-session-id`: 建议携带
- 响应：`Response<Map<String, List<WorkHourDraftVO>>>`

说明：按草稿“操作类型”分组返回，Map 的 key 为 `CREATE`（新增）、`UPDATE`（更新）、`DELETE`（删除）。前端应分别渲染三块区域：新增草稿/更新草稿/删除草稿；每个草稿行需展示 `workHourVO` 的核心字段与“删除草稿”操作。

成功响应（示例）：
```json
{
  "code": "0000",
  "info": "成功",
  "data": {
    "CREATE": [
      { "id": 10101, "workHourVO": { "id": 0, "code": "WH-NEW-001", "type": "MAIN" } }
    ],
    "UPDATE": [
      { "id": 10102, "workHourVO": { "id": 201, "code": "WH-001-01", "type": "SUB" } }
    ],
    "DELETE": [
      { "id": 10103, "workHourVO": { "id": 301, "code": "WH-OLD-001", "type": "MAIN" } }
    ]
  }
}
```

---

### 5.13 启用工时

- 方法: `POST`
- URL: `/enable`
- Headers:
  - `x-user-name`: 必填
- 表单/Query：
  - `workHourId`: Long 必填
- 响应：`Response<Boolean>`

请求示例：
```bash
curl -X POST 'http://localhost:8091/api/v1/workhour/enable' \
  -H 'x-user-name: alice' \
  -d 'workHourId=201'
```

---

### 5.14 禁用工时

- 方法: `POST`
- URL: `/disable`
- Headers:
  - `x-user-name`: 必填
- 表单/Query：
  - `workHourId`: Long 必填
- 响应：`Response<Boolean>`

---

### 5.15 删除工时

- 方法: `POST`
- URL: `/delete`
- Headers:
  - `x-user-name`: 必填
- Query：
  - `workHourId`: Long 必填
- 响应：`Response<Boolean>`

错误示例（主工时仍有子工时）：
```json
{ "code": "ERR_BIZ_105", "info": "主工时有子工时时不能删除", "data": null }
```

---

## 6. 典型业务流程与前端集成建议

- 会话获取：登录后调用 `/api/v1/lock/allocate_session`，缓存 `sessionId` 到本地并在后续请求头携带 `x-session-id`。
- 列表展示：`GET /query_main`（主工时），行展开时 `GET /query_sub?parentId=...`。
- 新增主工时：直接 `POST /create_main`。
- 新增子工时：对父工时获取锁（`/api/v1/lock/acquire_edit_lock`，`bizKey=parentId`）→ `POST /create_sub` → 释放锁。
- 编辑工时：对 `workHourId` 获取锁 → `POST /update`（请求头与体中均带 `sessionId`）→ 刷新 → 释放锁。
- 批量上传：`GET /download_template` 获取模板 → 填写 → `POST /batch_upload_sub` → 逐条展示成功/失败。
- 草稿箱：`GET /query_draft` 拉取当前会话所有工时草稿，根据 `key`（后端定义的草稿类型）聚合展示。

---

## 7. HTTP 状态码策略

- 业务成功/失败通常均返回 HTTP 200，具体成功/失败通过 `code` 字段判定。
- 文件下载异常可能返回 5xx。

---

## 8. 变更记录

- 2025-09-25：首次发布，覆盖工时模块全部接口与数据模型，补充交互流程与错误码。 

## 9. 编辑锁与会话接口（用于工时编辑/创建的并发控制）

> 前端在执行“创建子工时、编辑主/子工时”等会修改数据的操作时，应配合使用以下会话与编辑锁接口，确保并发安全与草稿正确合并。

### 9.1 分配会话 ID
- 方法: `POST`
- URL: `/api/v1/lock/allocate_session`
- Headers: `x-user-name`
- 请求体: 无
- 响应: `Response<Long>`（`data`为`sessionId`）

示例
```bash
curl -X POST 'http://localhost:8091/api/v1/lock/allocate_session' \
  -H 'x-user-name: alice'
```

### 9.2 获取编辑锁
- 方法: `POST`
- URL: `/api/v1/lock/acquire_edit_lock`
- Headers: `x-user-name`, `x-session-id`
- Content-Type: `application/json`
- 请求体
  - `bizKey: Long` 业务主键
    - 编辑主/子工时时：传当前 `workHourId`
    - 创建子工时时：传父工时 `parentId`
  - `ttl: Long` 锁超时时长，单位：分钟（建议 5）
- 响应: `Response<AcquireResultVO>`（`data.success: Boolean`、`data.sessionId: Long`）

示例
```bash
curl -X POST 'http://localhost:8091/api/v1/lock/acquire_edit_lock' \
  -H 'Content-Type: application/json' \
  -H 'x-user-name: alice' \
  -H 'x-session-id: 10001' \
  -d '{ "bizKey": 201, "ttl": 5 }'
```

### 9.3 释放编辑锁
- 方法: `POST`
- URL: `/api/v1/lock/release_edit_lock`
- Headers: `x-user-name`
- Query/Form: `bizKey: Long`（锁对应的业务主键）
- 响应: `Response<Boolean>`

示例
```bash
curl -X POST 'http://localhost:8091/api/v1/lock/release_edit_lock' \
  -H 'x-user-name: alice' \
  -d 'bizKey=201'
```

### 9.4 删除草稿（辅助能力）
- 方法: `POST`
- URL: `/api/v1/lock/delete_draft`
- Headers: `x-user-name`
- Query/Form: `draftId: Long`
- 响应: `Response<Boolean>`

示例
```bash
curl -X POST 'http://localhost:8091/api/v1/lock/delete_draft' \
  -H 'x-user-name: alice' \
  -d 'draftId=10102'
```

---

## 10. 操作逻辑与接口调用关联（逐功能说明）

以下说明将前端交互事件与后端接口强绑定，帮助开发者在正确的时机调用正确的接口。为避免误解，示例均默认已携带必要请求头。

### 10.1 进入工时列表页 / 刷新
- 触发：页面进入“工时管理”或点击“刷新”
- 调用：`GET /api/v1/workhour/query_main`
- 结果：渲染主工时表格
- 行展开：
  - 触发：用户展开某一主工时行
  - 调用：`GET /api/v1/workhour/query_sub?parentId={主工时ID}`
  - 结果：渲染该主工时的子工时列表

### 10.2 新增主工时（无锁流程）
- 触发：点击“新增主工时”
- 前置：如无 `x-session-id`，先 `POST /api/v1/lock/allocate_session` 获取会话并缓存
- 打开弹窗：空白表单（`type` 固定为 `MAIN`）
- 点击“保存”：`POST /api/v1/workhour/create_main`
- 成功：关闭弹窗，提示成功，刷新 `query_main`
- 取消/关闭：无锁，无需释放

### 10.3 新增子工时（对父工时加锁）
- 触发：在某主工时行点击“新增子工时”
- 获取锁：`POST /api/v1/lock/acquire_edit_lock`，`bizKey={parentId}`，`ttl≈5min`
  - 若失败：提示“当前主工时被 {lockedHolderDisplayName}/{lockHolder} 编辑中，预计释放：{expireTime}”，可提供“只读查看/稍后重试”入口
- 打开弹窗：预填 `parentId`，`type=SUB`
- 点击“保存”：`POST /api/v1/workhour/create_sub`
  - 成功：关闭弹窗，提示成功，刷新该主工时下的 `query_sub`
  - 根据约定：保存后“自动关闭”时 不释放锁（便于连续操作）。可由用户在页面停留期间继续新增子工时；超时后锁会自动失效。
- 点击“取消/关闭弹窗”或页面刷新：`POST /api/v1/lock/release_edit_lock`（`bizKey={parentId}`）

### 10.4 编辑工时（对当前工时加锁）
- 触发：点击某条主/子工时行“编辑”
- 获取锁：`POST /api/v1/lock/acquire_edit_lock`，`bizKey={workHourId}`，`ttl≈5min`
  - 若失败：提示“该工时正在被编辑（{lockedHolderDisplayName}/{lockHolder}，预计释放：{expireTime}）”，可提供“只读查看/稍后重试”入口
- 预加载：`GET /api/v1/workhour/detail?workHourId={workHourId}`（可选，用于对齐草稿合并视图）
- 打开弹窗：填充当前数据
- 点击“保存”：`POST /api/v1/workhour/update`（体内 `sessionId` 与头一致）
  - 成功：关闭弹窗，提示成功，刷新列表/子列表
  - 根据约定：保存后“自动关闭”时 不释放锁；用于后续连续操作（锁自然过期）。
- 点击“取消/关闭弹窗”或页面刷新：`POST /api/v1/lock/release_edit_lock`（`bizKey={workHourId}`）

### 10.5 批量上传子工时（无锁）
- 触发：点击“批量上传子工时”
- 可先下载模板：`GET /api/v1/workhour/download_template`
- 选择Excel文件后提交：`POST /api/v1/workhour/batch_upload_sub`
- 成功：对 `WorkHourBatchUploadResultVO[]` 逐条渲染结果（成功/失败行）
- 说明：无需锁，但需确认 `parentId` 正确

### 10.6 上传自定义模板（管理员/维护）
- 触发：模板维护入口上传新版模板
- 调用：`POST /api/v1/workhour/upload_template`
- 成功：提示成功；失败返回模板错误码（见上文）

### 10.7 草稿箱与清理
- 查看草稿：`GET /api/v1/workhour/query_draft`（建议带 `x-session-id`）
  - 返回 Map<opType, List<WorkHourDraftVO>>，其中 opType ∈ {`CREATE`, `UPDATE`, `DELETE`}；前端应按三个分区展示
- 删除草稿：`POST /api/v1/lock/delete_draft?draftId=...`（其中 draftId 来自 `WorkHourDraftVO.id`）
- 说明：草稿是服务端对未提交变更/合并结果的暂存视图；主/子工时列表查询时，后端已进行草稿合并，前端直接使用返回即可

### 10.8 启用/禁用/删除
- 启用：`POST /api/v1/workhour/enable`（`workHourId`）
- 禁用：`POST /api/v1/workhour/disable`（`workHourId`）
- 删除：`POST /api/v1/workhour/delete?workHourId=...`
- 说明：
  - 对主工时删除前需确保无子工时（否则返回 `ERR_BIZ_105`）
  - 这些操作不强制要求锁，但建议在敏感环境配合权限与二次确认

---

## 11. 事件 → 接口映射速查表

| 页面/操作 | 调用顺序与接口 |
|---|---|
| 进入工时页 | 1) `GET /workhour/query_main` |
| 展开子工时 | 1) `GET /workhour/query_sub?parentId=` |
| 新增主工时 | 1)（若无会话）`POST /lock/allocate_session` → 2) `POST /workhour/create_main` → 3) 刷新主列表 |
| 新增子工时 | 1) `POST /lock/acquire_edit_lock(bizKey=parentId)` → 2) `POST /workhour/create_sub` → 3) 刷新子列表 → 4)（取消/关闭/刷新）`POST /lock/release_edit_lock(bizKey=parentId)` |
| 编辑工时 | 1) `POST /lock/acquire_edit_lock(bizKey=workHourId)` → 2) （可选）`GET /workhour/detail` → 3) `POST /workhour/update` → 4) 刷新列表 → 5)（取消/关闭/刷新）`POST /lock/release_edit_lock(bizKey=workHourId)` |
| 批量上传 | 1)（可选）`GET /workhour/download_template` → 2) `POST /workhour/batch_upload_sub` |
| 模板上传 | 1) `POST /workhour/upload_template` |
| 草稿箱 | 1) `GET /workhour/query_draft` → 2)（可选）`POST /lock/delete_draft` |
| 启用/禁用/删除 | 1) `POST /workhour/enable|disable|delete` |

---

## 12. 时序示例

### 12.1 “编辑子工时”时序
1) 分配会话：`POST /lock/allocate_session`（若本地无会话）
2) 获取锁：`POST /lock/acquire_edit_lock { bizKey=workHourId, ttl }`
3) （可选）详情：`GET /workhour/detail?workHourId=`
4) 提交更新：`POST /workhour/update`
5) 刷新UI：`GET /workhour/query_main` 或 `GET /workhour/query_sub`
6) 退出：
   - 若“保存并自动关闭”：不释放锁（锁到期自动失效，可便于连续操作）
   - 若“取消/关闭/刷新页面”：`POST /lock/release_edit_lock`

### 12.2 “批量上传子工时”时序
1) （可选）下载模板：`GET /workhour/download_template`
2) 选择文件并上传：`POST /workhour/batch_upload_sub`
3) 展示逐行结果：渲染 `WorkHourBatchUploadResultVO[]`
4) 刷新父节点子工时：`GET /workhour/query_sub?parentId=`

---

## 13. 常见问题（FAQ）

- 获取锁失败怎么办？
  - 接口返回 `success=false` 或非 `0000`。提示“有人在编辑”，可提供“只读打开”或“稍后重试”。
- `sessionId` 缺失或不一致？
  - 后端会按非法参数处理（`0002`），请确保请求头与请求体一致，并在登录后立即分配并缓存会话。
- 工时代码重复冲突？
  - 返回 `ERR_BIZ_101`。请提示用户修改 `code` 后重试。
- 模板相关问题？
  - 模板缺失 `ERR_BIZ_202`、读取失败 `ERR_BIZ_203`，或文件校验未通过（大小/扩展名）。
- 删除主工时失败？
  - 可能仍有子工时，返回 `ERR_BIZ_105`。请先删除/迁移子工时。 