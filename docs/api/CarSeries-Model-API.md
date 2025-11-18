# 车系车型管理接口文档

## 文档说明

**版本**：v1.0  
**基础路径**：`/api/v1/series`  
**文档更新日期**：2025-10-24  
**负责人**：开发团队

---

## 目录

- [1. 接口概述](#1-接口概述)
- [2. 公共说明](#2-公共说明)
  - [2.1 请求头](#21-请求头)
  - [2.2 响应格式](#22-响应格式)
  - [2.3 状态码说明](#23-状态码说明)
  - [2.4 数据字典](#24-数据字典)
- [3. 车系管理接口](#3-车系管理接口)
  - [3.1 创建车系](#31-创建车系)
  - [3.2 更新车系](#32-更新车系)
  - [3.3 查询所有车系](#33-查询所有车系)
  - [3.4 分页查询车系](#34-分页查询车系)
  - [3.5 删除车系](#35-删除车系)
  - [3.6 查询车系草稿](#36-查询车系草稿)
- [4. 车型管理接口](#4-车型管理接口)
  - [4.1 创建车型](#41-创建车型)
  - [4.2 更新车型](#42-更新车型)
  - [4.3 查询所有车型](#43-查询所有车型)
  - [4.4 分页查询车型](#44-分页查询车型)
  - [4.5 根据车系ID查询车型](#45-根据车系id查询车型)
  - [4.6 删除车型](#46-删除车型)
  - [4.7 查询车型草稿](#47-查询车型草稿)
- [5. 测试用例](#5-测试用例)
- [6. 常见问题FAQ](#6-常见问题faq)
- [7. 业务流程图](#7-业务流程图)

---

## 1. 接口概述

车系车型管理接口提供了对汽车系列和车型的完整生命周期管理功能，包括创建、更新、查询、删除等操作。系统采用草稿机制，所有的创建、更新、删除操作都会先生成草稿，需要提交审核后才能正式生效。

**核心功能**：
- 车系的CRUD操作
- 车型的CRUD操作（支持图标文件上传）
- 分页查询和条件筛选
- 草稿管理和审核流程
- 编辑锁机制（防止并发编辑冲突）

**业务流程**：
1. 创建/编辑操作会自动生成草稿
2. 草稿会自动获取编辑锁，防止多人同时编辑
3. 草稿数据会自动合并到查询结果中显示
4. 编辑者可通过删除草稿接口释放编辑锁

**注意**：当前系统不涉及审核提交流程，草稿创建后会直接影响查询结果。

**核心流程图**：详见 [7. 业务流程图](#7-业务流程图)

---

## 2. 公共说明

### 2.1 请求头

所有接口都需要携带以下请求头：

| 请求头名称 | 类型 | 必填 | 说明 | 示例值 |
|----------|------|------|------|--------|
| Content-Type | String | 是 | 内容类型，JSON请求使用`application/json`，文件上传使用`multipart/form-data` | application/json |
| x-user-name | String | 是 | 当前登录用户名，用于标识操作人 | admin |
| x-session-id | String | 是 | 会话ID，用于草稿和锁管理 | 550e8400-e29b-41d4-a716-446655440000 |
| x-scope-id | String | 否 | 作用域ID，用于数据隔离，格式见说明 | CAR_SERIES 或 CAR_SERIES:1:CAR_MODEL |

**x-scope-id 格式说明**：
- 车系操作：`CAR_SERIES`
- 车型操作：`CAR_SERIES:{车系ID}:CAR_MODEL`（例如：`CAR_SERIES:1:CAR_MODEL`）

**x-session-id 获取说明**：
- sessionId在用户**第一次开始编辑操作**时调用 `POST /api/v1/draft/allocate_session` 接口获取
- 获取后应缓存到前端（建议使用localStorage或全局状态管理）
- 后续所有操作复用该sessionId，不需要每次都重新获取
- 只有在用户登出或sessionId失效时才需要重新获取

### 2.2 响应格式

所有接口返回统一的响应格式：

```json
{
  "code": "0000",
  "info": "success",
  "data": {
    // 具体业务数据
  }
}
```

**字段说明**：

| 字段名 | 类型 | 说明 |
|-------|------|------|
| code | String | 响应码，"0000"表示成功，其他表示失败 |
| info | String | 响应消息，成功时为"success"，失败时为具体错误信息 |
| data | Object/Array | 业务数据，具体结构根据接口不同而不同，失败时可能为null |

### 2.3 状态码说明

#### 2.3.1 基础状态码

| 状态码 | 说明 | 处理建议 |
|-------|------|---------|
| 0000 | 请求成功 | 正常处理返回的data数据 |
| 0001 | 未知失败 | 系统异常，显示错误信息，建议联系技术支持 |
| 0002 | 非法参数 | 参数校验失败，检查请求参数是否符合要求 |
| 2001 | 接口返回为空 | 业务逻辑返回空值 |

#### 2.3.2 车系车型业务错误码

| 状态码 | 说明 | 处理建议 |
|-------|------|---------|
| ERR_BIZ_001 | 车系编码已存在 | 更换车系编码或查询现有车系 |
| ERR_BIZ_002 | 车系编码不存在 | 检查车系编码是否正确 |
| ERR_BIZ_003 | 车型已存在 | 更换车型编码或查询现有车型 |
| ERR_BIZ_004 | 车型不存在 | 检查车型ID是否正确 |

#### 2.3.3 文件上传相关错误码

| 状态码 | 说明 | 处理建议 |
|-------|------|---------|
| ERR_BIZ_205 | 文件上传失败 | 检查文件格式和大小，重新上传 |
| ERR_BIZ_206 | 文件下载失败 | 检查文件路径，稍后重试 |

**说明**：
- 除上述预定义错误码外，业务异常还可能返回自定义错误信息，此时`code`字段可能为空或为通用错误码，具体错误原因请查看`info`字段
- 所有业务异常的详细错误描述都会在响应的`info`字段中返回，前端应优先展示`info`字段的内容

### 2.4 数据字典

#### 2.4.1 动力类型（PowerType）

| 代码 | 描述 | 说明 |
|------|------|------|
| GASOLINE | 汽油 | 传统汽油发动机 |
| DIESEL | 柴油 | 柴油发动机 |
| HYBRID | 混合动力 | 油电混合动力 |
| ELECTRIC | 纯电动 | 纯电动车型 |

#### 2.4.2 状态（Status）

| 代码 | 描述 | 说明 |
|------|------|------|
| ENABLED | 启用 | 数据已启用，正常使用 |
| DISABLED | 禁用 | 数据已禁用，不可使用 |
| DELETED | 删除 | 数据已标记为删除 |

#### 2.4.3 文件上传状态（FileStatus）

| 代码 | 描述 | 说明 |
|------|------|------|
| PENDING | 待上传 | 文件上传任务已创建，等待上传 |
| UPLOADING | 上传中 | 文件正在上传 |
| SUCCESS | 上传成功 | 文件上传完成 |
| FAILED | 上传失败 | 文件上传失败 |

---

## 3. 车系管理接口

### 3.1 创建车系

#### 接口说明
创建新的车系信息。创建操作会自动生成草稿，需要提交审核后才能正式生效。

#### 基本信息
- **接口地址**：`/api/v1/series/create_series`
- **请求方式**：`POST`
- **Content-Type**：`application/json`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 限制条件 | 示例值 |
|-------|------|------|------|---------|--------|
| seriesCode | String | 是 | 车系编码，全局唯一 | 不能为空，建议使用字母和数字组合 | BYD-TANG |
| brand | String | 是 | 品牌名称 | 不能为空 | 比亚迪 |
| seriesName | String | 是 | 车系名称 | 不能为空 | 唐DM |
| description | String | 否 | 车系描述 | 最大长度500字符 | 比亚迪旗舰SUV车型 |

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/series/create_series' \
  -H 'Content-Type: application/json' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000' \
  -H 'x-scope-id: CAR_SERIES' \
  -d '{
    "seriesCode": "BYD-TANG",
    "brand": "比亚迪",
    "seriesName": "唐DM",
    "description": "比亚迪旗舰SUV车型"
  }'
```

```javascript
// 前端调用示例（基于fetch）
const response = await fetch('/api/v1/series/create_series', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'x-user-name': 'admin',
    'x-session-id': sessionId,
    'x-scope-id': 'CAR_SERIES'
  },
  body: JSON.stringify({
    seriesCode: 'BYD-TANG',
    brand: '比亚迪',
    seriesName: '唐DM',
    description: '比亚迪旗舰SUV车型'
  })
});
const result = await response.json();
```

#### 响应参数

**成功响应**：

| 字段路径 | 类型 | 说明 | 示例值 |
|---------|------|------|--------|
| code | String | 状态码 | 0000 |
| info | String | 状态信息 | success |
| data | Object | 车系视图对象 | - |
| data.seriesId | Long | 车系ID | 1 |
| data.seriesCode | String | 车系编码 | BYD-TANG |
| data.brand | String | 品牌名称 | 比亚迪 |
| data.seriesName | String | 车系名称 | 唐DM |
| data.description | String | 车系描述 | 比亚迪旗舰SUV车型 |

#### 响应示例

**成功响应**：
```json
{
  "code": "0000",
  "info": "success",
  "data": {
    "seriesId": 1,
    "seriesCode": "BYD-TANG",
    "brand": "比亚迪",
    "seriesName": "唐DM",
    "description": "比亚迪旗舰SUV车型"
  }
}
```

**失败响应**：
```json
{
  "code": "0002",
  "info": "车系编码不能为空",
  "data": null
}
```

#### 异常情况

| 错误场景 | 响应示例 | 原因 | 解决方案 |
|---------|---------|------|---------|
| 参数校验失败 | `{"code":"0002","info":"车系编码不能为空","data":null}` | seriesCode参数缺失或为空 | 检查请求参数 |
| 参数校验失败 | `{"code":"0002","info":"品牌名称不能为空","data":null}` | brand参数缺失或为空 | 检查请求参数 |
| 参数校验失败 | `{"code":"0002","info":"车系名称不能为空","data":null}` | seriesName参数缺失或为空 | 检查请求参数 |
| 车系编码重复 | `{"code":"ERR_BIZ_001","info":"车系编码已存在","data":null}` | 数据库中已存在相同的车系编码 | 使用不同的车系编码 |

---

### 3.2 更新车系

#### 接口说明
更新已有的车系信息。更新操作会生成草稿，需要提交审核后才能正式生效。

#### 基本信息
- **接口地址**：`/api/v1/series/update_series`
- **请求方式**：`POST`
- **Content-Type**：`application/json`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 限制条件 | 示例值 |
|-------|------|------|------|---------|--------|
| seriesId | Long | 是 | 车系ID | 必须大于0，且车系必须存在 | 1 |
| seriesCode | String | 是 | 车系编码 | 不能为空 | BYD-TANG |
| brand | String | 是 | 品牌名称 | 不能为空 | 比亚迪 |
| seriesName | String | 是 | 车系名称 | 不能为空 | 唐DM-p |
| description | String | 否 | 车系描述 | 最大长度500字符 | 比亚迪旗舰SUV车型(更新版) |

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/series/update_series' \
  -H 'Content-Type: application/json' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000' \
  -H 'x-scope-id: CAR_SERIES' \
  -d '{
    "seriesId": 1,
    "seriesCode": "BYD-TANG",
    "brand": "比亚迪",
    "seriesName": "唐DM-p",
    "description": "比亚迪旗舰SUV车型(更新版)"
  }'
```

#### 响应示例

**成功响应**：
```json
{
  "code": "0000",
  "info": "success",
  "data": {
    "seriesId": 1,
    "seriesCode": "BYD-TANG",
    "brand": "比亚迪",
    "seriesName": "唐DM-p",
    "description": "比亚迪旗舰SUV车型(更新版)"
  }
}
```

**失败响应**：
```json
{
  "code": "0001",
  "info": "车系不存在",
  "data": null
}
```

#### 异常情况

| 错误场景 | 响应示例 | 原因 | 解决方案 |
|---------|---------|------|---------|
| 参数校验失败 | `{"code":"0002","info":"车系ID不能为空","data":null}` | seriesId参数缺失或为null | 检查请求参数 |
| 车系不存在 | `{"code":"0001","info":"车系不存在","data":null}` | 指定ID的车系不存在 | 确认车系ID是否正确 |

**说明**：更新操作前需要先获取编辑锁，如果锁获取失败，前端应在锁获取阶段就提示用户并终止操作，不会调用本更新接口。

---

### 3.3 查询所有车系

#### 接口说明
查询系统中所有的车系列表（不分页）。

#### 基本信息
- **接口地址**：`/api/v1/series/query_all_series`
- **请求方式**：`GET`
- **Content-Type**：`application/json`

#### 请求参数
无

#### 请求示例

```bash
curl -X GET 'http://localhost:8080/api/v1/series/query_all_series' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000'
```

#### 响应示例

**成功响应**：
```json
{
  "code": "0000",
  "info": "success",
  "data": [
    {
      "seriesId": 1,
      "seriesCode": "BYD-TANG",
      "brand": "比亚迪",
      "seriesName": "唐DM",
      "description": "比亚迪旗舰SUV车型"
    },
    {
      "seriesId": 2,
      "seriesCode": "BYD-HAN",
      "brand": "比亚迪",
      "seriesName": "汉EV",
      "description": "比亚迪旗舰轿车"
    }
  ]
}
```

---

### 3.4 分页查询车系

#### 接口说明
根据条件分页查询车系列表，支持多种查询条件组合。

#### 基本信息
- **接口地址**：`/api/v1/series/query_series_page`
- **请求方式**：`POST`
- **Content-Type**：`application/json`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 限制条件 | 示例值 |
|-------|------|------|------|---------|--------|
| code | String | 否 | 车系编码（精确匹配） | - | BYD-TANG |
| brand | String | 否 | 品牌名称（模糊匹配） | - | 比亚迪 |
| nameKeyword | String | 否 | 车系名称关键词（模糊匹配） | - | 唐 |
| descriptionKeyword | String | 否 | 描述关键词（模糊匹配） | - | SUV |
| pageNo | Integer | 否 | 页码，从1开始 | 默认值1 | 1 |
| pageSize | Integer | 否 | 每页大小 | 默认值10，建议范围1-100 | 10 |

**查询逻辑说明**：
- 所有条件之间为"AND"关系
- code为精确匹配
- brand、nameKeyword、descriptionKeyword为模糊匹配
- 空值参数将被忽略

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/series/query_series_page' \
  -H 'Content-Type: application/json' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000' \
  -d '{
    "brand": "比亚迪",
    "nameKeyword": "唐",
    "pageNo": 1,
    "pageSize": 10
  }'
```

#### 响应参数

| 字段路径 | 类型 | 说明 | 示例值 |
|---------|------|------|--------|
| code | String | 状态码 | 0000 |
| info | String | 状态信息 | success |
| data | Object | 分页数据对象 | - |
| data.pageNo | Integer | 当前页码 | 1 |
| data.pageSize | Integer | 每页大小 | 10 |
| data.total | Long | 总记录数 | 50 |
| data.totalPages | Integer | 总页数 | 5 |
| data.series | Array | 车系列表 | - |
| data.series[].seriesId | Long | 车系ID | 1 |
| data.series[].seriesCode | String | 车系编码 | BYD-TANG |
| data.series[].brand | String | 品牌名称 | 比亚迪 |
| data.series[].seriesName | String | 车系名称 | 唐DM |
| data.series[].description | String | 车系描述 | 比亚迪旗舰SUV车型 |

#### 响应示例

```json
{
  "code": "0000",
  "info": "success",
  "data": {
    "pageNo": 1,
    "pageSize": 10,
    "total": 2,
    "totalPages": 1,
    "series": [
      {
        "seriesId": 1,
        "seriesCode": "BYD-TANG",
        "brand": "比亚迪",
        "seriesName": "唐DM",
        "description": "比亚迪旗舰SUV车型"
      },
      {
        "seriesId": 3,
        "seriesCode": "BYD-TANG-EV",
        "brand": "比亚迪",
        "seriesName": "唐EV",
        "description": "比亚迪纯电SUV车型"
      }
    ]
  }
}
```

---

### 3.5 删除车系

#### 接口说明
删除指定的车系。删除操作会生成草稿，需要提交审核后才能正式生效。**注意：删除车系前需要先删除该车系下的所有车型。**

#### 基本信息
- **接口地址**：`/api/v1/series/delete_series`
- **请求方式**：`POST`
- **Content-Type**：`application/x-www-form-urlencoded`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 限制条件 | 示例值 |
|-------|------|------|------|---------|--------|
| seriesId | Long | 是 | 车系ID | 必须大于0 | 1 |

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/series/delete_series?seriesId=1' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000' \
  -H 'x-scope-id: CAR_SERIES'
```

#### 响应示例

**成功响应**：
```json
{
  "code": "0000",
  "info": "success",
  "data": true
}
```

**失败响应**：
```json
{
  "code": "0001",
  "info": "该车系下存在车型，无法删除",
  "data": false
}
```

#### 异常情况

| 错误场景 | 响应示例 | 原因 | 解决方案 |
|---------|---------|------|---------|
| 存在关联数据 | `{"code":"0001","info":"该车系下存在车型，无法删除","data":false}` | 车系下还有关联的车型 | 先删除所有关联车型 |
| 车系不存在 | `{"code":"ERR_BIZ_002","info":"车系编码不存在","data":false}` | 指定ID的车系不存在 | 确认车系ID是否正确 |

**说明**：删除操作前需要先获取编辑锁，如果锁获取失败，前端应在锁获取阶段就提示用户并终止操作，不会调用本删除接口。

---

### 3.6 查询车系草稿

#### 接口说明
查询车系的草稿记录，用于审核和草稿管理。

#### 基本信息
- **接口地址**：`/api/v1/series/series/query_draft`
- **请求方式**：`POST`
- **Content-Type**：`application/json`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 限制条件 | 示例值 |
|-------|------|------|------|---------|--------|
| scopeId | String | 否 | 作用域ID | - | CAR_SERIES |
| sessionId | String | 否 | 会话ID | - | 550e8400-e29b-41d4-a716-446655440000 |
| pageNo | Integer | 否 | 页码 | 默认值1 | 1 |
| pageSize | Integer | 否 | 每页大小 | 默认值10 | 10 |

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/series/series/query_draft' \
  -H 'Content-Type: application/json' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000' \
  -d '{
    "scopeId": "CAR_SERIES",
    "pageNo": 1,
    "pageSize": 10
  }'
```

#### 响应示例

```json
{
  "code": "0000",
  "info": "success",
  "data": {
    "pageNo": 1,
    "pageSize": 10,
    "total": 1,
    "totalPages": 1,
    "carSeriesDrafts": [
      {
        "id": 100,
        "carSeriesVO": {
          "seriesId": 1,
          "seriesCode": "BYD-TANG",
          "brand": "比亚迪",
          "seriesName": "唐DM-p",
          "description": "比亚迪旗舰SUV车型(草稿版本)"
        }
      }
    ]
  }
}
```

---

## 4. 车型管理接口

### 4.1 创建车型

#### 接口说明
创建新的车型信息。创建操作会自动生成草稿，需要提交审核后才能正式生效。**该接口支持车型图标文件上传（必填）**。

#### 基本信息
- **接口地址**：`/api/v1/series/create_model`
- **请求方式**：`POST`
- **Content-Type**：`multipart/form-data`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 限制条件 | 示例值 |
|-------|------|------|------|---------|--------|
| bizId | String | 是 | 业务ID，标识文件上传任务 | 不能为空，建议使用UUID | 7c9e6679-7425-40de-944b-e07fc1f90ae7 |
| modelCode | String | 是 | 车型编码，全局唯一 | 不能为空，建议使用字母和数字组合 | BYD-TANG-2024-DM |
| modelName | String | 是 | 车型名称 | 不能为空 | 2024款 唐DM-p 旗舰版 |
| brand | String | 是 | 品牌名称 | 不能为空 | 比亚迪 |
| powerType | String | 是 | 动力类型 | 必须为枚举值之一：GASOLINE/DIESEL/HYBRID/ELECTRIC | HYBRID |
| seriesId | Long | 是 | 所属车系ID | 必须大于0，且车系必须存在 | 1 |
| description | String | 否 | 车型描述 | 最大长度500字符 | 搭载DM-p超级混动技术 |
| iconFile | File | 是 | 车型图标文件 | 支持jpg/png/gif格式，大小不超过2MB | [binary data] |

**特别说明**：
- `bizId`用于关联文件上传任务，前端需要生成UUID作为bizId
- `iconFile`为车型图标，创建时必须上传
- 图标建议尺寸：200x200px，格式为png或jpg

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/series/create_model' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000' \
  -H 'x-scope-id: CAR_SERIES:1:CAR_MODEL' \
  -F 'bizId=7c9e6679-7425-40de-944b-e07fc1f90ae7' \
  -F 'modelCode=BYD-TANG-2024-DM' \
  -F 'modelName=2024款 唐DM-p 旗舰版' \
  -F 'brand=比亚迪' \
  -F 'powerType=HYBRID' \
  -F 'seriesId=1' \
  -F 'description=搭载DM-p超级混动技术' \
  -F 'iconFile=@/path/to/icon.png'
```

```javascript
// 前端调用示例（基于fetch和FormData）
const formData = new FormData();
formData.append('bizId', generateUUID());
formData.append('modelCode', 'BYD-TANG-2024-DM');
formData.append('modelName', '2024款 唐DM-p 旗舰版');
formData.append('brand', '比亚迪');
formData.append('powerType', 'HYBRID');
formData.append('seriesId', '1');
formData.append('description', '搭载DM-p超级混动技术');
formData.append('iconFile', fileInputElement.files[0]);

const response = await fetch('/api/v1/series/create_model', {
  method: 'POST',
  headers: {
    'x-user-name': 'admin',
    'x-session-id': sessionId,
    'x-scope-id': 'CAR_SERIES:1:CAR_MODEL'
  },
  body: formData
});
const result = await response.json();
```

#### 响应参数

| 字段路径 | 类型 | 说明 | 示例值 |
|---------|------|------|--------|
| code | String | 状态码 | 0000 |
| info | String | 状态信息 | success |
| data | Object | 车型视图对象 | - |
| data.modelId | Long | 车型ID | 10 |
| data.modelCode | String | 车型编码 | BYD-TANG-2024-DM |
| data.modelName | String | 车型名称 | 2024款 唐DM-p 旗舰版 |
| data.brand | String | 品牌名称 | 比亚迪 |
| data.powerTypeCode | String | 动力类型编码 | HYBRID |
| data.powerTypeDesc | String | 动力类型描述 | 混合动力 |
| data.statusCode | String | 车型状态编码 | ENABLED |
| data.statusDesc | String | 车型状态描述 | 启用 |
| data.seriesId | Long | 车系ID | 1 |
| data.seriesName | String | 车系名称 | 唐DM |
| data.iconPath | String | 图标路径 | /uploads/car-models/icon_xxxx.png |
| data.bizId | String | 业务ID | 7c9e6679-7425-40de-944b-e07fc1f90ae7 |
| data.fileStatusCode | String | 文件状态编码 | SUCCESS |
| data.fileStatusDesc | String | 文件状态描述 | 上传成功 |
| data.description | String | 车型描述 | 搭载DM-p超级混动技术 |

#### 响应示例

**成功响应**：
```json
{
  "code": "0000",
  "info": "success",
  "data": {
    "modelId": 10,
    "modelCode": "BYD-TANG-2024-DM",
    "modelName": "2024款 唐DM-p 旗舰版",
    "brand": "比亚迪",
    "powerTypeCode": "HYBRID",
    "powerTypeDesc": "混合动力",
    "statusCode": "ENABLED",
    "statusDesc": "启用",
    "seriesId": 1,
    "seriesName": "唐DM",
    "iconPath": "/uploads/car-models/icon_20251024_123456.png",
    "bizId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
    "fileStatusCode": "SUCCESS",
    "fileStatusDesc": "上传成功",
    "description": "搭载DM-p超级混动技术"
  }
}
```

**失败响应**：
```json
{
  "code": "0001",
  "info": "指定的车系不存在",
  "data": null
}
```

#### 异常情况

| 错误场景 | 响应示例 | 原因 | 解决方案 |
|---------|---------|------|---------|
| 参数校验失败 | `{"code":"0002","info":"业务ID不能为空","data":null}` | bizId参数缺失 | 检查请求参数 |
| 参数校验失败 | `{"code":"0002","info":"车型编码不能为空","data":null}` | modelCode参数缺失 | 检查请求参数 |
| 参数校验失败 | `{"code":"0002","info":"动力类型不能为空","data":null}` | powerType参数缺失 | 检查请求参数 |
| 参数校验失败 | `{"code":"0002","info":"车系ID不能为空","data":null}` | seriesId参数缺失 | 检查请求参数 |
| 车系不存在 | `{"code":"0001","info":"指定的车系不存在","data":null}` | seriesId对应的车系不存在 | 确认车系ID是否正确 |
| 无效枚举值 | `{"code":"0001","info":"Invalid PowerType code: XXX","data":null}` | powerType值不在枚举范围内 | 使用正确的动力类型值（GASOLINE/DIESEL/HYBRID/ELECTRIC） |
| 文件上传失败 | `{"code":"ERR_BIZ_205","info":"文件上传失败","data":null}` | 文件格式不支持或大小超限 | 检查文件格式（jpg/png/gif）和大小（≤2MB） |
| 车型编码重复 | `{"code":"ERR_BIZ_003","info":"车型已存在","data":null}` | 数据库中已存在相同的车型编码 | 使用不同的车型编码 |

---

### 4.2 更新车型

#### 接口说明
更新已有的车型信息。更新操作会生成草稿，需要提交审核后才能正式生效。**该接口支持车型图标文件上传（选填，如果不上传则保持原图标不变）**。

#### 基本信息
- **接口地址**：`/api/v1/series/update_model`
- **请求方式**：`POST`
- **Content-Type**：`multipart/form-data`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 限制条件 | 示例值 |
|-------|------|------|------|---------|--------|
| modelId | Long | 是 | 车型ID | 必须大于0，且车型必须存在 | 10 |
| bizId | String | 是 | 业务ID | 不能为空 | 7c9e6679-7425-40de-944b-e07fc1f90ae7 |
| modelCode | String | 是 | 车型编码 | 不能为空 | BYD-TANG-2024-DM-PRO |
| modelName | String | 是 | 车型名称 | 不能为空 | 2024款 唐DM-p 尊贵版 |
| powerType | String | 是 | 动力类型 | 必须为枚举值之一 | HYBRID |
| status | String | 否 | 车型状态 | 必须为枚举值之一：ENABLED/DISABLED/DELETED | ENABLED |
| description | String | 否 | 车型描述 | 最大长度500字符 | 搭载DM-p超级混动技术(升级版) |
| iconFile | File | 否 | 车型图标文件 | 支持jpg/png/gif格式，大小不超过2MB | [binary data] |

**特别说明**：
- 更新时如果不上传`iconFile`，则保持原图标不变
- 如果上传新的`iconFile`，会替换原有图标

#### 请求示例

```bash
# 更新车型信息（不更换图标）
curl -X POST 'http://localhost:8080/api/v1/series/update_model' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000' \
  -H 'x-scope-id: CAR_SERIES:1:CAR_MODEL' \
  -F 'modelId=10' \
  -F 'bizId=7c9e6679-7425-40de-944b-e07fc1f90ae7' \
  -F 'modelCode=BYD-TANG-2024-DM-PRO' \
  -F 'modelName=2024款 唐DM-p 尊贵版' \
  -F 'powerType=HYBRID' \
  -F 'description=搭载DM-p超级混动技术(升级版)'

# 更新车型信息（同时更换图标）
curl -X POST 'http://localhost:8080/api/v1/series/update_model' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000' \
  -H 'x-scope-id: CAR_SERIES:1:CAR_MODEL' \
  -F 'modelId=10' \
  -F 'bizId=7c9e6679-7425-40de-944b-e07fc1f90ae7' \
  -F 'modelCode=BYD-TANG-2024-DM-PRO' \
  -F 'modelName=2024款 唐DM-p 尊贵版' \
  -F 'powerType=HYBRID' \
  -F 'description=搭载DM-p超级混动技术(升级版)' \
  -F 'iconFile=@/path/to/new_icon.png'
```

#### 响应示例

**成功响应**：
```json
{
  "code": "0000",
  "info": "success",
  "data": {
    "modelId": 10,
    "modelCode": "BYD-TANG-2024-DM-PRO",
    "modelName": "2024款 唐DM-p 尊贵版",
    "brand": "比亚迪",
    "powerTypeCode": "HYBRID",
    "powerTypeDesc": "混合动力",
    "statusCode": "ENABLED",
    "statusDesc": "启用",
    "seriesId": 1,
    "seriesName": "唐DM",
    "iconPath": "/uploads/car-models/icon_20251024_123456.png",
    "bizId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
    "fileStatusCode": "SUCCESS",
    "fileStatusDesc": "上传成功",
    "description": "搭载DM-p超级混动技术(升级版)"
  }
}
```

#### 异常情况

| 错误场景 | 响应示例 | 原因 | 解决方案 |
|---------|---------|------|---------|
| 参数校验失败 | `{"code":"0002","info":"车型ID不能为空","data":null}` | modelId参数缺失 | 检查请求参数 |
| 车型不存在 | `{"code":"ERR_BIZ_004","info":"车型不存在","data":null}` | 指定ID的车型不存在 | 确认车型ID是否正确 |
| 无效枚举值 | `{"code":"0001","info":"Invalid PowerType code: XXX","data":null}` | powerType值不在枚举范围内 | 使用正确的动力类型值（GASOLINE/DIESEL/HYBRID/ELECTRIC） |
| 无效状态值 | `{"code":"0001","info":"Invalid Status code: XXX","data":null}` | status值不在枚举范围内 | 使用正确的状态值（ENABLED/DISABLED/DELETED） |

**说明**：更新操作前需要先获取编辑锁，如果锁获取失败，前端应在锁获取阶段就提示用户并终止操作，不会调用本更新接口。

---

### 4.3 查询所有车型

#### 接口说明
查询系统中所有的车型列表（不分页）。

#### 基本信息
- **接口地址**：`/api/v1/series/model/query_all_models`
- **请求方式**：`GET`
- **Content-Type**：`application/json`

#### 请求参数
无

#### 请求示例

```bash
curl -X GET 'http://localhost:8080/api/v1/series/model/query_all_models' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000'
```

#### 响应示例

```json
{
  "code": "0000",
  "info": "success",
  "data": [
    {
      "modelId": 10,
      "modelCode": "BYD-TANG-2024-DM",
      "modelName": "2024款 唐DM-p 旗舰版",
      "brand": "比亚迪",
      "powerTypeCode": "HYBRID",
      "powerTypeDesc": "混合动力",
      "statusCode": "ENABLED",
      "statusDesc": "启用",
      "seriesId": 1,
      "seriesName": "唐DM",
      "iconPath": "/uploads/car-models/icon_20251024_123456.png",
      "bizId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
      "fileStatusCode": "SUCCESS",
      "fileStatusDesc": "上传成功",
      "description": "搭载DM-p超级混动技术"
    }
  ]
}
```

---

### 4.4 分页查询车型

#### 接口说明
根据条件分页查询车型列表，支持多种查询条件组合。**必须指定车系ID**。

#### 基本信息
- **接口地址**：`/api/v1/series/model/query_model_page`
- **请求方式**：`POST`
- **Content-Type**：`application/json`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 限制条件 | 示例值 |
|-------|------|------|------|---------|--------|
| seriesId | Long | 是 | 车系ID | 必须大于0 | 1 |
| code | String | 否 | 车型编码（精确匹配） | - | BYD-TANG-2024-DM |
| brand | String | 否 | 品牌名称（模糊匹配） | - | 比亚迪 |
| nameKeyword | String | 否 | 车型名称关键词（模糊匹配） | - | 旗舰 |
| descriptionKeyword | String | 否 | 描述关键词（模糊匹配） | - | 混动 |
| powerType | String | 否 | 动力类型（精确匹配） | 必须为枚举值之一 | HYBRID |
| status | String | 否 | 车型状态（精确匹配） | 必须为枚举值之一 | ENABLED |
| pageNo | Integer | 是 | 页码，从1开始 | 必须大于0 | 1 |
| pageSize | Integer | 是 | 每页大小 | 建议范围1-100 | 10 |

**查询逻辑说明**：
- 所有条件之间为"AND"关系
- code、powerType、status为精确匹配
- brand、nameKeyword、descriptionKeyword为模糊匹配
- 空值参数将被忽略

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/series/model/query_model_page' \
  -H 'Content-Type: application/json' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000' \
  -d '{
    "seriesId": 1,
    "powerType": "HYBRID",
    "nameKeyword": "旗舰",
    "pageNo": 1,
    "pageSize": 10
  }'
```

#### 响应参数

| 字段路径 | 类型 | 说明 | 示例值 |
|---------|------|------|--------|
| code | String | 状态码 | 0000 |
| info | String | 状态信息 | success |
| data | Object | 分页数据对象 | - |
| data.pageNo | Integer | 当前页码 | 1 |
| data.pageSize | Integer | 每页大小 | 10 |
| data.total | Long | 总记录数 | 15 |
| data.totalPages | Integer | 总页数 | 2 |
| data.models | Array | 车型列表 | - |

#### 响应示例

```json
{
  "code": "0000",
  "info": "success",
  "data": {
    "pageNo": 1,
    "pageSize": 10,
    "total": 2,
    "totalPages": 1,
    "models": [
      {
        "modelId": 10,
        "modelCode": "BYD-TANG-2024-DM",
        "modelName": "2024款 唐DM-p 旗舰版",
        "brand": "比亚迪",
        "powerTypeCode": "HYBRID",
        "powerTypeDesc": "混合动力",
        "statusCode": "ENABLED",
        "statusDesc": "启用",
        "seriesId": 1,
        "seriesName": "唐DM",
        "iconPath": "/uploads/car-models/icon_20251024_123456.png",
        "bizId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
        "fileStatusCode": "SUCCESS",
        "fileStatusDesc": "上传成功",
        "description": "搭载DM-p超级混动技术"
      }
    ]
  }
}
```

#### 异常情况

| 错误场景 | 响应示例 | 原因 | 解决方案 |
|---------|---------|------|---------|
| 参数校验失败 | `{"code":"0002","info":"车系ID不能为空","data":null}` | seriesId参数缺失 | 检查请求参数 |
| 参数校验失败 | `{"code":"0002","info":"页码不能为空","data":null}` | pageNo参数缺失 | 检查请求参数 |
| 参数校验失败 | `{"code":"0002","info":"每页大小不能为空","data":null}` | pageSize参数缺失 | 检查请求参数 |

---

### 4.5 根据车系ID查询车型

#### 接口说明
查询指定车系下的所有车型（不分页）。

#### 基本信息
- **接口地址**：`/api/v1/series/model/query_models_by_series_id`
- **请求方式**：`GET`
- **Content-Type**：`application/json`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 限制条件 | 示例值 |
|-------|------|------|------|---------|--------|
| seriesId | Long | 是 | 车系ID（URL参数） | 必须大于0 | 1 |

#### 请求示例

```bash
curl -X GET 'http://localhost:8080/api/v1/series/model/query_models_by_series_id?seriesId=1' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000'
```

#### 响应示例

```json
{
  "code": "0000",
  "info": "success",
  "data": [
    {
      "modelId": 10,
      "modelCode": "BYD-TANG-2024-DM",
      "modelName": "2024款 唐DM-p 旗舰版",
      "brand": "比亚迪",
      "powerTypeCode": "HYBRID",
      "powerTypeDesc": "混合动力",
      "statusCode": "ENABLED",
      "statusDesc": "启用",
      "seriesId": 1,
      "seriesName": "唐DM",
      "iconPath": "/uploads/car-models/icon_20251024_123456.png",
      "bizId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
      "fileStatusCode": "SUCCESS",
      "fileStatusDesc": "上传成功",
      "description": "搭载DM-p超级混动技术"
    }
  ]
}
```

#### 异常情况

| 错误场景 | 响应示例 | 原因 | 解决方案 |
|---------|---------|------|---------|
| 参数校验失败 | `{"code":"0001","info":"车系ID不能为空或小于等于0","data":null}` | seriesId参数无效 | 检查请求参数，确保seriesId大于0 |

---

### 4.6 删除车型

#### 接口说明
删除指定的车型。删除操作会生成草稿，需要提交审核后才能正式生效。

#### 基本信息
- **接口地址**：`/api/v1/series/model/delete_model`
- **请求方式**：`POST`
- **Content-Type**：`application/x-www-form-urlencoded`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 限制条件 | 示例值 |
|-------|------|------|------|---------|--------|
| modelId | Long | 是 | 车型ID | 必须大于0 | 10 |

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/series/model/delete_model?modelId=10' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000' \
  -H 'x-scope-id: CAR_SERIES:1:CAR_MODEL'
```

#### 响应示例

**成功响应**：
```json
{
  "code": "0000",
  "info": "success",
  "data": true
}
```

**失败响应**：
```json
{
  "code": "ERR_BIZ_004",
  "info": "车型不存在",
  "data": false
}
```

#### 异常情况

| 错误场景 | 响应示例 | 原因 | 解决方案 |
|---------|---------|------|---------|
| 车型不存在 | `{"code":"ERR_BIZ_004","info":"车型不存在","data":false}` | 指定ID的车型不存在 | 确认车型ID是否正确 |

**说明**：删除操作前需要先获取编辑锁，如果锁获取失败，前端应在锁获取阶段就提示用户并终止操作，不会调用本删除接口。

---

### 4.7 查询车型草稿

#### 接口说明
查询车型的草稿记录，用于审核和草稿管理。

#### 基本信息
- **接口地址**：`/api/v1/series/model/query_draft`
- **请求方式**：`POST`
- **Content-Type**：`application/json`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 限制条件 | 示例值 |
|-------|------|------|------|---------|--------|
| scopeId | String | 否 | 作用域ID | - | CAR_SERIES:1:CAR_MODEL |
| sessionId | String | 否 | 会话ID | - | 550e8400-e29b-41d4-a716-446655440000 |
| pageNo | Integer | 否 | 页码 | 默认值1 | 1 |
| pageSize | Integer | 否 | 每页大小 | 默认值10 | 10 |

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/series/model/query_draft' \
  -H 'Content-Type: application/json' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 550e8400-e29b-41d4-a716-446655440000' \
  -d '{
    "scopeId": "CAR_SERIES:1:CAR_MODEL",
    "pageNo": 1,
    "pageSize": 10
  }'
```

#### 响应示例

```json
{
  "code": "0000",
  "info": "success",
  "data": {
    "pageNo": 1,
    "pageSize": 10,
    "total": 1,
    "totalPages": 1,
    "carModelDrafts": [
      {
        "id": 200,
        "carModelVO": {
          "modelId": 10,
          "modelCode": "BYD-TANG-2024-DM-PRO",
          "modelName": "2024款 唐DM-p 尊贵版",
          "brand": "比亚迪",
          "powerTypeCode": "HYBRID",
          "powerTypeDesc": "混合动力",
          "statusCode": "ENABLED",
          "statusDesc": "启用",
          "seriesId": 1,
          "seriesName": "唐DM",
          "iconPath": "/uploads/car-models/icon_20251024_123456.png",
          "bizId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
          "fileStatusCode": "SUCCESS",
          "fileStatusDesc": "上传成功",
          "description": "搭载DM-p超级混动技术(草稿版本)"
        }
      }
    ]
  }
}
```

---

## 5. 测试用例

### 5.1 创建车系 - 正常场景

**测试目标**：验证创建车系的基本功能

```json
POST /api/v1/series/create_series

Headers:
{
  "Content-Type": "application/json",
  "x-user-name": "testuser",
  "x-session-id": "test-session-001",
  "x-scope-id": "CAR_SERIES"
}

Body:
{
  "seriesCode": "TEST-SERIES-001",
  "brand": "测试品牌",
  "seriesName": "测试车系",
  "description": "这是一个测试车系"
}

Expected Response:
{
  "code": "0000",
  "info": "success",
  "data": {
    "seriesId": <自动生成>,
    "seriesCode": "TEST-SERIES-001",
    "brand": "测试品牌",
    "seriesName": "测试车系",
    "description": "这是一个测试车系"
  }
}
```

### 5.2 创建车系 - 异常场景（缺少必填参数）

**测试目标**：验证参数校验功能

```json
POST /api/v1/series/create_series

Body:
{
  "seriesCode": "TEST-SERIES-002",
  "brand": "测试品牌"
  // 缺少必填字段 seriesName
}

Expected Response:
{
  "code": "0002",
  "info": "车系名称不能为空",
  "data": null
}
```

### 5.3 创建车系 - 异常场景（重复编码）

**测试目标**：验证唯一性约束

```json
POST /api/v1/series/create_series

Body:
{
  "seriesCode": "TEST-SERIES-001",  // 使用已存在的编码
  "brand": "测试品牌",
  "seriesName": "重复测试车系"
}

Expected Response:
{
  "code": "ERR_BIZ_001",
  "info": "车系编码已存在",
  "data": null
}
```

### 5.4 创建车型 - 正常场景

**测试目标**：验证创建车型的基本功能（含文件上传）

```bash
POST /api/v1/series/create_model

Headers:
{
  "x-user-name": "testuser",
  "x-session-id": "test-session-001",
  "x-scope-id": "CAR_SERIES:1:CAR_MODEL"
}

FormData:
{
  "bizId": "test-biz-001",
  "modelCode": "TEST-MODEL-001",
  "modelName": "测试车型",
  "brand": "测试品牌",
  "powerType": "GASOLINE",
  "seriesId": "1",
  "description": "这是一个测试车型",
  "iconFile": <binary file data>
}

Expected Response:
{
  "code": "0000",
  "info": "success",
  "data": {
    "modelId": <自动生成>,
    "modelCode": "TEST-MODEL-001",
    "modelName": "测试车型",
    "brand": "测试品牌",
    "powerTypeCode": "GASOLINE",
    "powerTypeDesc": "汽油",
    "statusCode": "ENABLED",
    "statusDesc": "启用",
    "seriesId": 1,
    "seriesName": "测试车系",
    "iconPath": "/uploads/car-models/icon_<timestamp>.png",
    "bizId": "test-biz-001",
    "fileStatusCode": "SUCCESS",
    "fileStatusDesc": "上传成功",
    "description": "这是一个测试车型"
  }
}
```

### 5.5 创建车型 - 异常场景（无效的动力类型）

**测试目标**：验证枚举类型校验

```bash
POST /api/v1/series/create_model

FormData:
{
  "bizId": "test-biz-002",
  "modelCode": "TEST-MODEL-002",
  "modelName": "测试车型2",
  "brand": "测试品牌",
  "powerType": "INVALID_TYPE",  // 无效的动力类型
  "seriesId": "1",
  "iconFile": <binary file data>
}

Expected Response:
{
  "code": "0001",
  "info": "Invalid PowerType code: INVALID_TYPE",
  "data": null
}
```

### 5.6 创建车型 - 异常场景（车系不存在）

**测试目标**：验证外键约束

```bash
POST /api/v1/series/create_model

FormData:
{
  "bizId": "test-biz-003",
  "modelCode": "TEST-MODEL-003",
  "modelName": "测试车型3",
  "brand": "测试品牌",
  "powerType": "GASOLINE",
  "seriesId": "99999",  // 不存在的车系ID
  "iconFile": <binary file data>
}

Expected Response:
{
  "code": "0001",
  "info": "指定的车系不存在",
  "data": null
}
```

### 5.7 分页查询车系 - 正常场景

**测试目标**：验证分页查询功能

```json
POST /api/v1/series/query_series_page

Body:
{
  "brand": "测试",
  "nameKeyword": "车系",
  "pageNo": 1,
  "pageSize": 10
}

Expected Response:
{
  "code": "0000",
  "info": "success",
  "data": {
    "pageNo": 1,
    "pageSize": 10,
    "total": <总数>,
    "totalPages": <总页数>,
    "series": [
      {
        "seriesId": 1,
        "seriesCode": "TEST-SERIES-001",
        "brand": "测试品牌",
        "seriesName": "测试车系",
        "description": "这是一个测试车系"
      }
    ]
  }
}
```

### 5.8 删除车系 - 异常场景（存在关联车型）

**测试目标**：验证级联删除保护

```bash
POST /api/v1/series/delete_series?seriesId=1

Expected Response:
{
  "code": "0001",
  "info": "该车系下存在车型，无法删除",
  "data": false
}
```

### 5.9 测试数据集合

**车系测试数据**：

```json
[
  {
    "seriesCode": "BYD-TANG",
    "brand": "比亚迪",
    "seriesName": "唐DM",
    "description": "比亚迪旗舰SUV"
  },
  {
    "seriesCode": "BYD-HAN",
    "brand": "比亚迪",
    "seriesName": "汉EV",
    "description": "比亚迪旗舰轿车"
  },
  {
    "seriesCode": "TESLA-MODEL3",
    "brand": "特斯拉",
    "seriesName": "Model 3",
    "description": "特斯拉入门轿车"
  }
]
```

**车型测试数据**：

```json
[
  {
    "bizId": "uuid-001",
    "modelCode": "BYD-TANG-2024-DM-P",
    "modelName": "2024款 唐DM-p 旗舰版",
    "brand": "比亚迪",
    "powerType": "HYBRID",
    "seriesId": 1,
    "description": "搭载DM-p超级混动技术"
  },
  {
    "bizId": "uuid-002",
    "modelCode": "TESLA-MODEL3-2024-LONG",
    "modelName": "2024款 Model 3 长续航版",
    "brand": "特斯拉",
    "powerType": "ELECTRIC",
    "seriesId": 3,
    "description": "668公里CLTC续航"
  }
]
```

---

## 6. 常见问题FAQ

### 6.1 关于草稿机制

**Q: 为什么创建/更新/删除操作后数据没有立即生效？**

A: 系统采用草稿机制，所有的CUD操作都会先生成草稿，需要通过审核流程提交后才能正式生效。这样设计是为了：
- 防止误操作
- 支持多人协作编辑
- 提供审核和回滚能力

**Q: 如何查看我创建的草稿？**

A: 使用对应的草稿查询接口：
- 车系草稿：`POST /api/v1/series/series/query_draft`
- 车型草稿：`POST /api/v1/series/model/query_draft`

### 6.2 关于编辑锁

**Q: 什么是编辑锁？为什么会出现"正被其他用户编辑"的提示？**

A: 编辑锁是防止并发编辑冲突的机制。当用户开始编辑某条记录时，系统会自动获取编辑锁，其他用户在锁释放前无法编辑该记录。锁会在以下情况释放：
- 用户提交审核后
- 用户主动取消编辑
- 锁超时（默认30分钟）

**Q: 编辑锁是如何工作的？**

A: 
1. **获取锁**：在执行编辑/删除操作前，前端需要先调用编辑锁接口获取锁
2. **锁验证**：如果锁被其他用户持有，接口会返回失败，并告知当前锁持有者和预计释放时间
3. **执行操作**：只有成功获取锁后，前端才能继续调用业务接口（更新/删除）
4. **释放锁**：操作完成后，数据进入草稿状态，锁会持续持有直到提交审核

**特别说明**：编辑锁的获取是通过独立的编辑锁接口完成的，不是在车系车型业务接口中获取。因此在车系车型的更新/删除接口的异常情况中，不会出现"编辑锁冲突"的错误，因为前端在调用业务接口前就已经获取并验证了锁。

**Q: 如何解决编辑锁冲突？**

A: 
1. 等待当前编辑者完成操作（锁会自动释放）
2. 联系当前编辑者协调
3. 等待锁超时（默认30分钟）

### 6.3 关于文件上传

**Q: 创建车型时必须上传图标吗？**

A: 是的，创建车型时`iconFile`字段为必填。更新车型时可以选择不上传，不上传则保持原图标不变。

**Q: 支持哪些图标文件格式？大小限制是多少？**

A: 
- 支持格式：JPG、PNG、GIF
- 大小限制：2MB以内
- 建议尺寸：200x200px

**Q: bizId是什么？如何生成？**

A: `bizId`是业务ID，用于标识文件上传任务。建议前端使用UUID生成，例如：
```javascript
const bizId = generateUUID(); // 例如：7c9e6679-7425-40de-944b-e07fc1f90ae7
```

### 6.4 关于分页查询

**Q: 分页查询支持哪些查询条件？**

A: 
- 车系查询：支持车系编码（精确）、品牌（模糊）、名称（模糊）、描述（模糊）
- 车型查询：支持车型编码（精确）、品牌（模糊）、名称（模糊）、描述（模糊）、动力类型（精确）、状态（精确）

**Q: 查询条件之间是什么关系？**

A: 所有查询条件之间都是"AND"关系，即同时满足所有非空条件。

### 6.5 关于scopeId

**Q: scopeId是什么？必须填写吗？**

A: `scopeId`是作用域ID，用于数据隔离和草稿管理。虽然不是强制必填，但建议按以下规则填写：
- 车系操作：`CAR_SERIES`
- 车型操作：`CAR_SERIES:{车系ID}:CAR_MODEL`

**Q: 如果不填scopeId会怎样？**

A: 不填写也可以正常使用，但可能影响草稿的作用域隔离和查询。

### 6.6 关于删除操作

**Q: 删除车系时提示"该车系下存在车型"怎么办？**

A: 必须先删除该车系下的所有车型，然后才能删除车系。这是为了保证数据完整性。

**Q: 删除操作可以恢复吗？**

A: 删除操作会生成草稿，在提交审核前可以通过草稿查询接口查看和恢复。审核通过后数据将被标记为"已删除"状态，而不是物理删除。

### 6.7 关于动力类型

**Q: 系统支持哪些动力类型？**

A: 
- `GASOLINE`：汽油
- `DIESEL`：柴油
- `HYBRID`：混合动力
- `ELECTRIC`：纯电动

### 6.8 关于错误处理

**Q: 如何判断接口调用是否成功？**

A: 检查响应中的`code`字段：
- `"0000"`表示成功
- 其他值表示失败，具体错误信息见`info`字段

**Q: 如何处理业务错误码（ERR_BIZ_XXX）？**

A: 业务错误码是系统预定义的业务异常，前端应该：
1. 识别具体的错误码，做针对性处理：
   - `ERR_BIZ_001`（车系编码已存在）：提示用户更换车系编码
   - `ERR_BIZ_002`（车系编码不存在）：提示用户检查车系信息
   - `ERR_BIZ_003`（车型已存在）：提示用户更换车型编码
   - `ERR_BIZ_004`（车型不存在）：提示用户检查车型信息
   - `ERR_BIZ_205`（文件上传失败）：提示用户检查文件格式和大小后重试
2. 对于没有特殊处理的业务错误，直接展示`info`字段的内容给用户即可

**Q: 遇到"非法参数"（code=0002）错误怎么办？**

A: 
1. 检查必填参数是否都已提供
2. 检查参数类型是否正确（如Long类型不要传字符串）
3. 检查枚举类型的值是否在允许的范围内
4. 查看`info`字段的详细错误信息（如"车系编码不能为空"、"品牌名称不能为空"等）

**Q: 遇到"未知失败"（code=0001）错误怎么办？**

A:
1. 这是通用的业务异常或系统异常错误码
2. 重点查看`info`字段，其中包含了具体的错误信息
3. 常见的info信息包括：
   - "车系不存在"
   - "车型不存在" 
   - "指定的车系不存在"
   - "该车系正被其他用户编辑"
   - "Invalid PowerType code: XXX"
   - 等其他业务错误信息
4. 如果info信息不明确，请联系技术支持并提供完整的请求参数

---

## 7. 业务流程图

### 7.1 创建车系流程

```mermaid
flowchart TD
    Start([前端：用户填写车系信息]) --> SetScope[设置scopeId=CAR_SERIES]
    SetScope --> CheckSession{是否已有sessionId?}
    CheckSession -->|否| AllocateSession[调用分配会话接口<br/>POST /api/v1/draft/allocate_session]
    AllocateSession --> CacheSessionId[获得并缓存sessionId]
    CheckSession -->|是| UseCache[使用缓存的sessionId]
    CacheSessionId --> CallCreate[调用创建车系接口<br/>POST /api/v1/series/create_series]
    UseCache --> CallCreate
    
    CallCreate --> ValidateParams{参数校验}
    ValidateParams -->|失败| ReturnError1[返回错误<br/>code: 0002<br/>info: 具体参数错误]
    ValidateParams -->|成功| CheckDuplicate{检查车系编码<br/>是否重复}
    
    CheckDuplicate -->|重复| ReturnError2[返回错误<br/>code: ERR_BIZ_001<br/>info: 车系编码已存在]
    CheckDuplicate -->|不重复| CreateDraft[创建车系草稿<br/>自动获取编辑锁]
    
    CreateDraft --> ReturnSuccess[返回成功<br/>code: 0000<br/>data: CarSeriesVO]
    ReturnSuccess --> ShowData[前端：展示创建结果<br/>数据处于草稿状态]
    ShowData --> Note1[注：当前系统不涉及审核流程<br/>草稿会自动合并到查询结果]
    Note1 --> End([流程结束])
    
    ReturnError1 --> ShowError1[前端：显示错误信息]
    ReturnError2 --> ShowError2[前端：提示用户更换编码]
    ShowError1 --> End
    ShowError2 --> End
    
    style Start fill:#e1f5ff
    style End fill:#e1f5ff
    style ReturnSuccess fill:#d4edda
    style ReturnError1 fill:#f8d7da
    style ReturnError2 fill:#f8d7da
    style CreateDraft fill:#fff3cd
    style Note1 fill:#ffeaa7
```

### 7.2 创建车型流程（含文件上传）

```mermaid
flowchart TD
    Start([前端：用户填写车型信息]) --> SelectFile[用户选择车型图标文件]
    SelectFile --> GenBizId[生成UUID作为bizId]
    GenBizId --> SetScope[设置scopeId=CAR_SERIES:车系ID:CAR_MODEL]
    SetScope --> CheckSession{是否已有sessionId?}
    CheckSession -->|否| AllocateSession[调用分配会话接口<br/>POST /api/v1/draft/allocate_session]
    AllocateSession --> CacheSessionId[获得并缓存sessionId]
    CheckSession -->|是| UseCache[使用缓存的sessionId]
    
    CacheSessionId --> PrepareFormData[准备FormData<br/>包含文件和其他字段]
    UseCache --> PrepareFormData
    PrepareFormData --> CallCreate[调用创建车型接口<br/>POST /api/v1/series/create_model<br/>Content-Type: multipart/form-data]
    
    CallCreate --> ValidateParams{参数校验}
    ValidateParams -->|失败| ReturnError1[返回错误<br/>code: 0002<br/>info: 具体参数错误]
    ValidateParams -->|成功| CheckSeries{检查车系<br/>是否存在}
    
    CheckSeries -->|不存在| ReturnError2[返回错误<br/>code: 0001<br/>info: 指定的车系不存在]
    CheckSeries -->|存在| ValidateEnum{验证枚举值<br/>powerType}
    
    ValidateEnum -->|无效| ReturnError3[返回错误<br/>code: 0001<br/>info: Invalid PowerType code]
    ValidateEnum -->|有效| UploadFile[上传图标文件到MinIO]
    
    UploadFile --> UploadSuccess{上传成功?}
    UploadSuccess -->|失败| ReturnError4[返回错误<br/>code: ERR_BIZ_205<br/>info: 文件上传失败]
    UploadSuccess -->|成功| CreateDraft[创建车型草稿<br/>保存文件路径<br/>自动获取编辑锁]
    
    CreateDraft --> ReturnSuccess[返回成功<br/>code: 0000<br/>data: CarModelVO<br/>包含iconPath和fileStatus]
    ReturnSuccess --> ShowData[前端：展示创建结果<br/>显示车型图标<br/>数据处于草稿状态]
    ShowData --> Note2[注：当前系统不涉及审核流程<br/>草稿会自动合并到查询结果]
    Note2 --> End([流程结束])
    
    ReturnError1 --> ShowError[前端：显示错误信息]
    ReturnError2 --> ShowError
    ReturnError3 --> ShowError
    ReturnError4 --> ShowError
    ShowError --> End
    
    style Start fill:#e1f5ff
    style End fill:#e1f5ff
    style ReturnSuccess fill:#d4edda
    style ReturnError1 fill:#f8d7da
    style ReturnError2 fill:#f8d7da
    style ReturnError3 fill:#f8d7da
    style ReturnError4 fill:#f8d7da
    style UploadFile fill:#fff3cd
    style CreateDraft fill:#fff3cd
    style Note2 fill:#ffeaa7
```

### 7.3 更新车系流程（含编辑锁）

```mermaid
flowchart TD
    Start([前端：用户点击编辑车系]) --> SetScope[设置scopeId=CAR_SERIES]
    SetScope --> GetLock[调用获取编辑锁接口<br/>POST /api/v1/draft/acquire_edit_lock<br/>参数: bizType=CAR_SERIES, bizKey=车系ID]
    
    GetLock --> LockResult{编辑锁获取结果}
    LockResult -->|失败-被锁定| ShowLockInfo[显示锁占用信息<br/>当前编辑者<br/>预计释放时间]
    ShowLockInfo --> UserChoice{用户选择}
    UserChoice -->|取消| End([流程结束])
    UserChoice -->|等待重试| GetLock
    
    LockResult -->|成功| ShowEditForm[显示编辑表单<br/>填充原有数据]
    ShowEditForm --> UserEdit[用户修改车系信息]
    UserEdit --> UserSubmit{用户操作}
    
    UserSubmit -->|取消编辑| ReleaseLock[调用释放编辑锁接口<br/>POST /api/v1/draft/release_edit_lock]
    ReleaseLock --> End
    
    UserSubmit -->|提交更新| CallUpdate[调用更新车系接口<br/>POST /api/v1/series/update_series]
    
    CallUpdate --> ValidateParams{参数校验}
    ValidateParams -->|失败| ReturnError1[返回错误<br/>code: 0002<br/>info: 具体参数错误]
    ValidateParams -->|成功| CheckExists{车系是否存在}
    
    CheckExists -->|不存在| ReturnError2[返回错误<br/>code: 0001<br/>info: 车系不存在]
    CheckExists -->|存在| UpdateDraft[更新车系草稿<br/>编辑锁保持锁定]
    
    UpdateDraft --> ReturnSuccess[返回成功<br/>code: 0000<br/>data: CarSeriesVO]
    ReturnSuccess --> ShowSuccess[前端：显示更新成功<br/>数据处于草稿状态<br/>不释放编辑锁]
    ShowSuccess --> RecordLocked[记录该车系ID<br/>进入永久锁定集合]
    RecordLocked --> Note3[注：当前系统不涉及审核流程<br/>草稿会自动合并到查询结果<br/>编辑者可通过删除草稿释放锁]
    Note3 --> End
    
    ReturnError1 --> ShowError[前端：显示错误<br/>不释放锁，等待重试]
    ReturnError2 --> ShowError
    ShowError --> UserRetry{用户选择}
    UserRetry -->|重试| CallUpdate
    UserRetry -->|取消| ReleaseLock
    
    style Start fill:#e1f5ff
    style End fill:#e1f5ff
    style ReturnSuccess fill:#d4edda
    style ReturnError1 fill:#f8d7da
    style ReturnError2 fill:#f8d7da
    style GetLock fill:#fff3cd
    style UpdateDraft fill:#fff3cd
    style RecordLocked fill:#ffeaa7
    style Note3 fill:#ffeaa7
```

### 7.4 删除车系/车型流程（含编辑锁）

```mermaid
flowchart TD
    Start([前端：用户点击删除]) --> SetScope[设置scopeId]
    SetScope --> GetLock[调用获取编辑锁接口<br/>POST /api/v1/draft/acquire_edit_lock]
    
    GetLock --> LockResult{编辑锁获取结果}
    LockResult -->|失败-被锁定| ShowLockInfo[显示锁占用信息<br/>当前编辑者<br/>预计释放时间]
    ShowLockInfo --> End1([用户无法删除<br/>流程结束])
    
    LockResult -->|成功| ShowConfirm[弹出确认对话框<br/>确定删除XXX吗?]
    ShowConfirm --> UserChoice{用户选择}
    
    UserChoice -->|取消| ReleaseLock[调用释放编辑锁接口<br/>POST /api/v1/draft/release_edit_lock]
    ReleaseLock --> End2([流程结束])
    
    UserChoice -->|确认删除| CallDelete[调用删除接口<br/>POST /api/v1/series/delete_series 或<br/>POST /api/v1/series/model/delete_model]
    
    CallDelete --> CheckConstraint{检查约束}
    CheckConstraint -->|车系下有车型| ReturnError1[返回错误<br/>code: 0001<br/>info: 该车系下存在车型，无法删除]
    CheckConstraint -->|记录不存在| ReturnError2[返回错误<br/>code: ERR_BIZ_002/004<br/>info: 车系/车型不存在]
    
    CheckConstraint -->|可以删除| DeleteToDraft[标记删除<br/>生成删除草稿<br/>编辑锁保持锁定]
    
    DeleteToDraft --> ReturnSuccess[返回成功<br/>code: 0000<br/>data: true]
    ReturnSuccess --> ShowSuccess[前端：显示删除成功提示<br/>数据已保存为草稿<br/>提交审核前将保持锁定]
    ShowSuccess --> RecordLocked[记录该ID<br/>进入永久锁定集合<br/>不释放编辑锁]
    RecordLocked --> RefreshList[刷新列表数据]
    RefreshList --> Note4[注：当前系统不涉及审核流程<br/>删除操作已生成草稿<br/>编辑者可通过删除草稿释放锁]
    Note4 --> End3([流程结束])
    
    ReturnError1 --> ShowError[前端：显示错误<br/>释放编辑锁]
    ReturnError2 --> ShowError
    ShowError --> ReleaseLockOnError[调用释放编辑锁接口]
    ReleaseLockOnError --> End4([流程结束])
    
    style Start fill:#e1f5ff
    style End1 fill:#e1f5ff
    style End2 fill:#e1f5ff
    style End3 fill:#e1f5ff
    style End4 fill:#e1f5ff
    style ReturnSuccess fill:#d4edda
    style ReturnError1 fill:#f8d7da
    style ReturnError2 fill:#f8d7da
    style GetLock fill:#fff3cd
    style DeleteToDraft fill:#fff3cd
    style RecordLocked fill:#ffeaa7
    style Note4 fill:#ffeaa7
```

### 7.5 分页查询流程

```mermaid
flowchart TD
    Start([前端：用户访问列表页面]) --> PrepareParams[准备查询参数<br/>pageNo, pageSize<br/>可选的筛选条件]
    PrepareParams --> CallQuery[调用分页查询接口<br/>POST /api/v1/series/query_series_page 或<br/>POST /api/v1/series/model/query_model_page]
    
    CallQuery --> ValidateParams{参数校验}
    ValidateParams -->|失败| ReturnError[返回错误<br/>code: 0002<br/>info: 参数错误信息]
    ValidateParams -->|成功| QueryDB[查询数据库<br/>应用筛选条件]
    
    QueryDB --> MergeDraft[合并草稿数据<br/>将草稿内容覆盖到列表]
    MergeDraft --> ReturnSuccess[返回成功<br/>code: 0000<br/>data: PageVO<br/>包含总数、总页数、数据列表]
    
    ReturnSuccess --> RenderList[前端：渲染列表]
    RenderList --> ShowDraftMark[标记草稿状态的数据<br/>例如：显示草稿标识]
    ShowDraftMark --> ShowPagination[显示分页组件<br/>总页数、当前页]
    ShowPagination --> UserAction{用户操作}
    
    UserAction -->|切换页码| UpdatePageNo[更新pageNo参数]
    UpdatePageNo --> CallQuery
    
    UserAction -->|修改筛选条件| UpdateFilters[更新筛选参数]
    UpdateFilters --> CallQuery
    
    UserAction -->|刷新列表| CallQuery
    
    UserAction -->|其他操作| End([继续其他流程])
    
    ReturnError --> ShowError[前端：显示错误信息]
    ShowError --> End
    
    style Start fill:#e1f5ff
    style End fill:#e1f5ff
    style ReturnSuccess fill:#d4edda
    style ReturnError fill:#f8d7da
    style MergeDraft fill:#fff3cd
    style ShowDraftMark fill:#ffeaa7
```

### 7.6 草稿查询流程（编辑者查看自己的草稿）

```mermaid
flowchart TD
    Start([编辑者：查看我的草稿]) --> SetParams[设置查询参数<br/>scopeId: 当前作用域<br/>sessionId: 当前会话]
    SetParams --> CallDraftQuery[调用草稿查询接口<br/>POST /api/v1/series/series/query_draft 或<br/>POST /api/v1/series/model/query_draft]
    
    CallDraftQuery --> ReturnDrafts[返回草稿列表<br/>包含草稿ID和草稿数据]
    ReturnDrafts --> ShowDraftList[前端：展示我的草稿列表<br/>显示操作类型和草稿状态]
    
    ShowDraftList --> GroupByType[按操作类型分组显示<br/>创建/更新/删除]
    GroupByType --> ShowStats[显示统计信息<br/>共X条草稿<br/>待提交X条]
    
    ShowStats --> UserAction{用户操作}
    
    UserAction -->|查看草稿详情| ShowDetail[展示草稿详细信息<br/>显示变更内容<br/>对比原始数据]
    ShowDetail --> UserAction
    
    UserAction -->|继续编辑| GoToEdit[跳转到编辑页面<br/>加载草稿数据<br/>继续修改]
    GoToEdit --> End1([继续编辑流程])
    
    UserAction -->|删除草稿| ConfirmDelete{确认删除?}
    ConfirmDelete -->|取消| UserAction
    ConfirmDelete -->|确认| CallDisable[调用禁用草稿接口<br/>POST /api/v1/draft/disable_draft<br/>释放编辑锁]
    CallDisable --> RefreshList[刷新草稿列表]
    RefreshList --> ShowDraftList
    
    UserAction -->|刷新列表| CallDraftQuery
    
    UserAction -->|返回| End2([流程结束])
    
    style Start fill:#e1f5ff
    style End1 fill:#e1f5ff
    style End2 fill:#e1f5ff
    style ShowDraftList fill:#d4edda
    style ShowDetail fill:#fff3cd
    style GoToEdit fill:#d1ecf1
```

**说明**：
- 草稿查询功能是为了让编辑者查看自己当前所有的编辑操作
- 编辑者可以查看草稿详情、继续编辑或删除不需要的草稿
- 当前系统不涉及审核提交流程，草稿的删除由编辑者自己控制
- 删除草稿时会自动释放该草稿持有的编辑锁

### 7.7 编辑锁生命周期

```mermaid
stateDiagram-v2
    [*] --> 未锁定: 数据初始状态
    
    未锁定 --> 锁定中: 用户获取编辑锁成功
    未锁定 --> 未锁定: 锁被占用，获取失败
    
    锁定中 --> 草稿锁定: 完成编辑/删除操作<br/>生成草稿
    锁定中 --> 未锁定: 用户取消编辑<br/>释放锁
    锁定中 --> 未锁定: 锁超时(30分钟)<br/>自动释放
    
    草稿锁定 --> 未锁定: 用户删除草稿<br/>释放锁
    草稿锁定 --> 草稿锁定: 继续编辑<br/>保持锁定
    
    未锁定 --> [*]: 流程结束
    
    note right of 锁定中
        用户正在编辑
        其他用户无法获取锁
        锁持有时间: 最长30分钟
    end note
    
    note right of 草稿锁定
        草稿已生成
        草稿数据自动合并到查询结果
        锁持续持有
        其他用户无法编辑
        用户可继续编辑或删除草稿
    end note
```

**说明**：
- 当前系统不涉及审核流程，编辑者可以通过调用`disable_draft`接口来删除草稿并释放编辑锁
- sessionId在用户第一次开始编辑时获取并缓存（如localStorage），后续所有操作复用该sessionId
- 这样避免了每次操作都要调用分配会话接口，提升了性能

### 7.8 完整的前端交互时序图

```mermaid
sequenceDiagram
    participant User as 用户
    participant FE as 前端
    participant Lock as 编辑锁服务
    participant API as 业务接口
    participant Draft as 草稿服务
    participant DB as 数据库
    
    Note over User,DB: 场景：更新车系
    
    User->>FE: 点击"编辑"按钮
    FE->>Lock: POST /draft/acquire_edit_lock<br/>{bizType:CAR_SERIES, bizKey:车系ID}
    
    alt 锁获取失败
        Lock-->>FE: {success:false, lockHolder:"张三"}
        FE-->>User: 提示：该车系正被张三编辑
    else 锁获取成功
        Lock-->>FE: {success:true, sessionId:12345}
        FE->>API: GET 车系详情
        API-->>FE: 返回车系数据
        FE-->>User: 显示编辑表单
        
        User->>FE: 修改数据并提交
        FE->>API: POST /series/update_series<br/>Headers: x-session-id:12345
        API->>Draft: 创建/更新草稿
        Draft->>DB: 保存草稿数据
        API-->>FE: {code:"0000", data:CarSeriesVO}
        FE-->>User: 提示：更新成功
        
        Note over FE,Draft: 编辑锁保持锁定，不释放<br/>草稿数据会自动合并到查询结果
        
        Note over User,DB: === 当前系统不涉及审核流程 ===
        
        User->>FE: 查看草稿列表
        FE->>Draft: POST /series/series/query_draft
        Draft-->>FE: 返回草稿列表
        FE-->>User: 显示所有草稿
        
        User->>FE: 删除不需要的草稿
        FE->>Draft: POST /draft/disable_draft<br/>{draftId:100}
        Draft->>Lock: 释放编辑锁
        Draft->>DB: 删除草稿记录
        Draft-->>FE: {code:"0000", data:true}
        FE-->>User: 提示：草稿已删除，锁已释放
    end
```

### 流程图说明

1. **创建流程**：无需编辑锁，直接创建草稿
2. **更新/删除流程**：必须先获取编辑锁，操作成功后锁保持锁定
3. **编辑锁机制**：
   - 获取锁 → 执行操作 → 生成草稿 → 保持锁定
   - 如果获取锁失败，不允许继续操作
   - 编辑者可以通过删除草稿来释放锁
4. **草稿合并**：查询接口会自动将草稿数据合并到返回结果中
5. **草稿管理**：编辑者通过草稿查询接口查看自己的所有草稿，可以继续编辑或删除

**重要说明**：
- ⚠️ 流程图中涉及的"审核流程"（如7.1、7.2、7.3、7.4中的提交审核、审核通过等步骤）仅为完整业务流程的展示
- ✅ **当前系统实际不涉及审核提交功能**，草稿创建后会自动合并到查询结果中
- ✅ 编辑锁的释放通过调用删除草稿接口（disable_draft）来实现
- ✅ 草稿查询主要用于编辑者查看和管理自己的编辑操作
- ✅ sessionId在用户第一次开始编辑时获取并缓存，后续操作复用该sessionId

---

## 附录

### A. 完整的接口清单

| 序号 | 接口名称 | 请求方式 | 接口地址 |
|-----|---------|---------|---------|
| 1 | 创建车系 | POST | /api/v1/series/create_series |
| 2 | 更新车系 | POST | /api/v1/series/update_series |
| 3 | 查询所有车系 | GET | /api/v1/series/query_all_series |
| 4 | 分页查询车系 | POST | /api/v1/series/query_series_page |
| 5 | 删除车系 | POST | /api/v1/series/delete_series |
| 6 | 查询车系草稿 | POST | /api/v1/series/series/query_draft |
| 7 | 创建车型 | POST | /api/v1/series/create_model |
| 8 | 更新车型 | POST | /api/v1/series/update_model |
| 9 | 查询所有车型 | GET | /api/v1/series/model/query_all_models |
| 10 | 分页查询车型 | POST | /api/v1/series/model/query_model_page |
| 11 | 根据车系ID查询车型 | GET | /api/v1/series/model/query_models_by_series_id |
| 12 | 删除车型 | POST | /api/v1/series/model/delete_model |
| 13 | 查询车型草稿 | POST | /api/v1/series/model/query_draft |

### B. 版本历史

| 版本 | 日期 | 修订内容 | 修订人 |
|-----|------|---------|--------|
| v1.0 | 2025-10-24 | 初始版本，包含所有车系车型管理接口 | 开发团队 |



---

**文档结束**

