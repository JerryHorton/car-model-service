# 编辑锁与草稿管理接口文档

## 文档说明

**版本**：v1.0  
**基础路径**：`/api/v1/lock`  
**文档更新日期**：2025-10-24  
**负责人**：开发团队

---

## 目录

- [1. 接口概述](#1-接口概述)
- [2. 公共说明](#2-公共说明)
- [3. 会话管理接口](#3-会话管理接口)
  - [3.1 分配会话](#31-分配会话)
- [4. 编辑锁管理接口](#4-编辑锁管理接口)
  - [4.1 获取编辑锁](#41-获取编辑锁)
  - [4.2 释放编辑锁](#42-释放编辑锁)
- [5. 草稿管理接口](#5-草稿管理接口)
  - [5.1 删除草稿](#51-删除草稿)
- [6. 测试用例](#6-测试用例)
- [7. 常见问题FAQ](#7-常见问题faq)
- [8. 使用流程图](#8-使用流程图)

---

## 1. 接口概述

编辑锁与草稿管理接口提供了完整的并发编辑控制和草稿管理功能，确保多用户环境下的数据一致性。

**核心功能**：
- 会话管理：为用户分配唯一的会话ID
- 编辑锁管理：防止多用户同时编辑同一数据
- 草稿管理：管理编辑产生的草稿数据

**业务场景**：
1. 用户第一次编辑时，获取sessionId并缓存
2. 更新/删除操作前，必须先获取编辑锁
3. 锁获取成功后才能执行业务操作
4. 操作完成后，草稿自动生成并持有锁
5. 用户可删除不需要的草稿，释放编辑锁

---

## 2. 公共说明

### 2.1 请求头

所有接口都需要携带以下请求头：

| 请求头名称 | 类型 | 必填 | 说明 | 示例值 |
|----------|------|------|------|--------|
| Content-Type | String | 是 | 内容类型 | application/json |
| x-user-name | String | 是 | 当前登录用户名 | admin |
| x-session-id | String | 部分必填 | 会话ID，除分配会话接口外都需要 | 12345 |

**说明**：
- `x-session-id` 通过"分配会话"接口获取
- 第一次获取后应缓存到前端，后续复用

### 2.2 响应格式

所有接口返回统一的响应格式：

```json
{
  "code": "0000",
  "info": "success",
  "data": {}
}
```

### 2.3 业务类型（bizType）

| 业务类型代码 | 说明 | 使用场景 |
|------------|------|---------|
| CAR_SERIES | 车系 | 车系的创建、更新、删除 |
| CAR_MODEL | 车型 | 车型的创建、更新、删除 |
| WORK_HOUR | 工时 | 工时数据管理 |
| PART | 备件 | 备件数据管理 |
| USAGE | 用法 | 用法数据管理 |

---

## 3. 会话管理接口

### 3.1 分配会话

#### 接口说明
为当前用户分配一个唯一的会话ID（sessionId），用于后续的草稿和锁管理。

**重要提示**：
- sessionId在用户第一次编辑操作时获取
- 获取后应缓存到前端（localStorage或全局状态）
- 后续所有操作复用该sessionId，不需要每次重新获取
- 只有在用户登出或sessionId失效时才需要重新获取

#### 基本信息
- **接口地址**：`/api/v1/lock/allocate_session`
- **请求方式**：`POST`
- **Content-Type**：`application/x-www-form-urlencoded`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 示例值 |
|-------|------|------|------|--------|
| bizType | String | 是 | 业务类型 | CAR_SERIES |

**bizType 可选值**：
- `CAR_SERIES` - 车系
- `CAR_MODEL` - 车型
- `WORK_HOUR` - 工时
- `PART` - 备件
- `USAGE` - 用法

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/lock/allocate_session?bizType=CAR_SERIES' \
  -H 'x-user-name: admin'
```

```javascript
// 前端调用示例
async function getSessionId(bizType) {
  // 先检查缓存
  let sessionId = localStorage.getItem('sessionId');
  
  if (!sessionId) {
    const response = await fetch(`/api/v1/lock/allocate_session?bizType=${bizType}`, {
      method: 'POST',
      headers: {
        'x-user-name': getCurrentUser()
      }
    });
    const result = await response.json();
    
    if (result.code === '0000') {
      sessionId = result.data;
      // 缓存到localStorage
      localStorage.setItem('sessionId', sessionId);
    }
  }
  
  return sessionId;
}
```

#### 响应参数

| 字段路径 | 类型 | 说明 | 示例值 |
|---------|------|------|--------|
| code | String | 状态码 | 0000 |
| info | String | 状态信息 | success |
| data | Long | 会话ID | 12345 |

#### 响应示例

**成功响应**：
```json
{
  "code": "0000",
  "info": "success",
  "data": 12345
}
```

**失败响应**：
```json
{
  "code": "0001",
  "info": "未找到对应的编辑锁服务",
  "data": null
}
```

#### 异常情况

| 错误场景 | 响应示例 | 原因 | 解决方案 |
|---------|---------|------|---------|
| bizType无效 | `{"code":"0001","info":"未找到对应的编辑锁服务"}` | 传入了不支持的bizType | 检查bizType是否正确 |
| 用户未登录 | `{"code":"0001","info":"用户未登录"}` | x-user-name请求头缺失 | 检查请求头 |

---

## 4. 编辑锁管理接口

### 4.1 获取编辑锁

#### 接口说明
在执行更新或删除操作前，必须先调用此接口获取编辑锁。锁获取成功后，其他用户无法编辑该数据，直到锁被释放。

**使用场景**：
- 编辑车系前获取锁
- 编辑车型前获取锁
- 删除数据前获取锁

**锁的特性**：
- 同一数据同时只能被一个用户锁定
- 锁有过期时间（默认30分钟）
- 锁超时后自动释放
- 编辑成功后，锁保持持有状态（不自动释放）

#### 基本信息
- **接口地址**：`/api/v1/lock/acquire_edit_lock`
- **请求方式**：`POST`
- **Content-Type**：`application/json`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 限制条件 | 示例值 |
|-------|------|------|------|---------|--------|
| bizType | String | 是 | 业务类型 | 必须是支持的业务类型 | CAR_SERIES |
| bizKey | Long | 是 | 业务键（数据ID） | 必须大于0 | 1 |
| ttl | Long | 否 | 锁的超时时间（分钟） | 建议10-60分钟 | 30 |

**参数说明**：
- `bizType`：标识要锁定的业务类型
- `bizKey`：标识要锁定的具体数据（如车系ID、车型ID）
- `ttl`：锁的有效期，单位为分钟，默认30分钟

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/lock/acquire_edit_lock' \
  -H 'Content-Type: application/json' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 12345' \
  -d '{
    "bizType": "CAR_SERIES",
    "bizKey": 1,
    "ttl": 30
  }'
```

```javascript
// 前端调用示例
async function acquireEditLock(bizType, bizKey, ttl = 30) {
  const response = await fetch('/api/v1/lock/acquire_edit_lock', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'x-user-name': getCurrentUser(),
      'x-session-id': await getSessionId(bizType)
    },
    body: JSON.stringify({
      bizType,
      bizKey,
      ttl
    })
  });
  
  const result = await response.json();
  
  if (result.code === '0000') {
    const lockResult = result.data;
    
    if (!lockResult.success) {
      // 锁被占用
      const message = `该记录正被 ${lockResult.lockedHolderDisplayName} 编辑\n预计释放时间：${lockResult.expireTime}`;
      throw new Error(message);
    }
    
    return lockResult;
  } else {
    throw new Error(result.info);
  }
}
```

#### 响应参数

| 字段路径 | 类型 | 说明 | 示例值 |
|---------|------|------|--------|
| code | String | 状态码 | 0000 |
| info | String | 状态信息 | success |
| data | Object | 获取锁结果对象 | - |
| data.success | Boolean | 是否成功获取锁 | true |
| data.sessionId | Long | 会话ID | 12345 |
| data.lockHolder | String | 锁持有者用户名（失败时） | admin |
| data.lockedHolderDisplayName | String | 锁持有者显示名称（失败时） | 管理员 |
| data.expireTime | String | 锁过期时间（失败时） | 2025-10-24T14:30:00 |

#### 响应示例

**获取成功**：
```json
{
  "code": "0000",
  "info": "success",
  "data": {
    "success": true,
    "sessionId": 12345,
    "lockHolder": null,
    "lockedHolderDisplayName": null,
    "expireTime": null
  }
}
```

**锁被占用**：
```json
{
  "code": "0000",
  "info": "success",
  "data": {
    "success": false,
    "sessionId": null,
    "lockHolder": "zhangsan",
    "lockedHolderDisplayName": "张三",
    "expireTime": "2025-10-24T14:30:00"
  }
}
```

**参数错误**：
```json
{
  "code": "0002",
  "info": "bizType不能为空",
  "data": null
}
```

#### 异常情况

| 错误场景 | 响应示例 | 原因 | 解决方案 |
|---------|---------|------|---------|
| 参数缺失 | `{"code":"0002","info":"bizType不能为空"}` | 缺少必填参数 | 检查请求参数 |
| 参数缺失 | `{"code":"0002","info":"bizKey不能为空"}` | 缺少必填参数 | 检查请求参数 |
| bizType无效 | `{"code":"0001","info":"未找到对应的编辑锁服务"}` | bizType不支持 | 使用正确的bizType |
| 锁被占用 | `{"code":"0000","data":{"success":false,...}}` | 其他用户持有锁 | 等待锁释放或联系锁持有者 |

#### 前端处理建议

```javascript
// 完整的编辑流程
async function editCarSeries(seriesId) {
  try {
    // 1. 获取编辑锁
    const lockResult = await acquireEditLock('CAR_SERIES', seriesId, 30);
    
    if (!lockResult.success) {
      // 锁被占用，显示提示
      showWarning(`该车系正被 ${lockResult.lockedHolderDisplayName} 编辑，预计释放时间：${lockResult.expireTime}`);
      return;
    }
    
    // 2. 锁获取成功，打开编辑对话框
    const seriesData = await fetchSeriesData(seriesId);
    showEditDialog(seriesData);
    
    // 3. 用户修改并提交
    // ... 业务逻辑
    
  } catch (error) {
    showError(error.message);
  }
}
```

---

### 4.2 释放编辑锁

#### 接口说明
释放指定数据的编辑锁，允许其他用户编辑该数据。

**使用场景**：
- 用户取消编辑时主动释放锁
- 删除操作失败时释放锁
- 用户放弃编辑时释放锁

**注意事项**：
- ⚠️ 如果编辑操作已成功并生成草稿，**不应**调用此接口释放锁
- ✅ 草稿生成后，锁应保持持有，直到用户删除草稿
- ✅ 只在用户取消编辑或操作失败时才释放锁

#### 基本信息
- **接口地址**：`/api/v1/lock/release_edit_lock`
- **请求方式**：`POST`
- **Content-Type**：`application/x-www-form-urlencoded`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 示例值 |
|-------|------|------|------|--------|
| bizKey | Long | 是 | 业务键（数据ID） | 1 |
| bizType | String | 是 | 业务类型 | CAR_SERIES |

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/lock/release_edit_lock?bizKey=1&bizType=CAR_SERIES' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 12345'
```

```javascript
// 前端调用示例
async function releaseEditLock(bizType, bizKey) {
  const response = await fetch(`/api/v1/lock/release_edit_lock?bizKey=${bizKey}&bizType=${bizType}`, {
    method: 'POST',
    headers: {
      'x-user-name': getCurrentUser(),
      'x-session-id': await getSessionId(bizType)
    }
  });
  
  const result = await response.json();
  
  if (result.code === '0000' && result.data === true) {
    console.log('锁已释放');
    return true;
  } else {
    console.warn('锁释放失败');
    return false;
  }
}
```

#### 响应参数

| 字段路径 | 类型 | 说明 | 示例值 |
|---------|------|------|--------|
| code | String | 状态码 | 0000 |
| info | String | 状态信息 | success |
| data | Boolean | 是否成功释放 | true |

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
  "info": "未找到对应的编辑锁服务",
  "data": false
}
```

#### 异常情况

| 错误场景 | 响应示例 | 原因 | 解决方案 |
|---------|---------|------|---------|
| bizType无效 | `{"code":"0001","info":"未找到对应的编辑锁服务","data":false}` | bizType不支持 | 使用正确的bizType |
| 锁不存在 | `{"code":"0000","data":false}` | 该数据没有被锁定 | 正常情况，可忽略 |

#### 使用场景示例

```javascript
// 场景1：用户取消编辑
async function cancelEdit(bizType, bizKey) {
  try {
    await releaseEditLock(bizType, bizKey);
    closeEditDialog();
  } catch (error) {
    console.error('释放锁失败:', error);
  }
}

// 场景2：删除操作失败后释放锁
async function deleteCarSeries(seriesId) {
  try {
    // 先获取锁
    await acquireEditLock('CAR_SERIES', seriesId);
    
    // 用户确认
    const confirmed = await showConfirm('确定删除吗？');
    if (!confirmed) {
      // 用户取消，释放锁
      await releaseEditLock('CAR_SERIES', seriesId);
      return;
    }
    
    // 执行删除
    await deleteSeriesAPI(seriesId);
    
    // 删除成功，生成草稿，不释放锁
  } catch (error) {
    // 删除失败，释放锁
    await releaseEditLock('CAR_SERIES', seriesId);
    showError(error.message);
  }
}
```

---

## 5. 草稿管理接口

### 5.1 删除草稿

#### 接口说明
删除指定ID的草稿，同时自动释放该草稿持有的编辑锁。

**重要说明**：
- ✅ 删除草稿会自动释放编辑锁
- ✅ 删除后，其他用户可以编辑该数据
- ✅ 删除后，草稿的修改内容将被丢弃，数据恢复为原值
- ⚠️ 此操作不可恢复，请谨慎使用

**使用场景**：
- 用户放弃草稿中的修改
- 用户确认不需要某个草稿
- 清理不需要的草稿数据

#### 基本信息
- **接口地址**：`/api/v1/lock/disable_draft`
- **请求方式**：`POST`
- **Content-Type**：`application/x-www-form-urlencoded`

#### 请求参数

| 参数名 | 类型 | 必填 | 说明 | 示例值 |
|-------|------|------|------|--------|
| draftId | Long | 是 | 草稿ID | 100 |

#### 请求示例

```bash
curl -X POST 'http://localhost:8080/api/v1/lock/disable_draft?draftId=100' \
  -H 'x-user-name: admin' \
  -H 'x-session-id: 12345'
```

```javascript
// 前端调用示例
async function deleteDraft(draftId) {
  // 确认删除
  const confirmed = await showConfirm(
    '确定删除草稿吗？\n删除后将释放编辑锁，修改内容将被丢弃。'
  );
  
  if (!confirmed) {
    return false;
  }
  
  const response = await fetch(`/api/v1/lock/disable_draft?draftId=${draftId}`, {
    method: 'POST',
    headers: {
      'x-user-name': getCurrentUser(),
      'x-session-id': await getSessionId()
    }
  });
  
  const result = await response.json();
  
  if (result.code === '0000' && result.data === true) {
    showSuccess('草稿已删除，编辑锁已释放');
    return true;
  } else {
    showError('删除草稿失败');
    return false;
  }
}
```

#### 响应参数

| 字段路径 | 类型 | 说明 | 示例值 |
|---------|------|------|--------|
| code | String | 状态码 | 0000 |
| info | String | 状态信息 | success |
| data | Boolean | 是否成功删除 | true |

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
  "info": "草稿不存在",
  "data": false
}
```

#### 异常情况

| 错误场景 | 响应示例 | 原因 | 解决方案 |
|---------|---------|------|---------|
| 草稿不存在 | `{"code":"0001","info":"草稿不存在","data":false}` | draftId无效 | 确认草稿ID是否正确 |
| 无权限删除 | `{"code":"0001","info":"无权限删除该草稿","data":false}` | 非草稿创建者 | 只能删除自己的草稿 |

#### 完整使用示例

```javascript
// 草稿管理页面
class DraftManager {
  // 显示草稿列表
  async showDraftList() {
    const drafts = await fetchDrafts();
    renderDraftList(drafts);
  }
  
  // 删除草稿
  async handleDeleteDraft(draftId, draftName) {
    const confirmed = await showConfirm(
      `确定删除草稿"${draftName}"吗？\n` +
      '删除后：\n' +
      '1. 编辑锁将被释放\n' +
      '2. 草稿的修改内容将被丢弃\n' +
      '3. 数据将恢复为原值\n' +
      '此操作不可恢复！'
    );
    
    if (!confirmed) {
      return;
    }
    
    const success = await deleteDraft(draftId);
    
    if (success) {
      // 刷新草稿列表
      await this.showDraftList();
      
      // 通知列表页刷新（移除草稿标识）
      EventBus.emit('draft-deleted');
    }
  }
}
```

---

## 6. 测试用例

### 6.1 分配会话 - 正常场景

```json
POST /api/v1/lock/allocate_session?bizType=CAR_SERIES

Headers:
{
  "x-user-name": "testuser"
}

Expected Response:
{
  "code": "0000",
  "info": "success",
  "data": 12345
}
```

### 6.2 获取编辑锁 - 成功场景

```json
POST /api/v1/lock/acquire_edit_lock

Headers:
{
  "Content-Type": "application/json",
  "x-user-name": "testuser",
  "x-session-id": "12345"
}

Body:
{
  "bizType": "CAR_SERIES",
  "bizKey": 1,
  "ttl": 30
}

Expected Response:
{
  "code": "0000",
  "info": "success",
  "data": {
    "success": true,
    "sessionId": 12345,
    "lockHolder": null,
    "lockedHolderDisplayName": null,
    "expireTime": null
  }
}
```

### 6.3 获取编辑锁 - 锁被占用场景

```json
POST /api/v1/lock/acquire_edit_lock

Body:
{
  "bizType": "CAR_SERIES",
  "bizKey": 1,
  "ttl": 30
}

Expected Response:
{
  "code": "0000",
  "info": "success",
  "data": {
    "success": false,
    "sessionId": null,
    "lockHolder": "zhangsan",
    "lockedHolderDisplayName": "张三",
    "expireTime": "2025-10-24T14:30:00"
  }
}
```

### 6.4 释放编辑锁 - 正常场景

```bash
POST /api/v1/lock/release_edit_lock?bizKey=1&bizType=CAR_SERIES

Expected Response:
{
  "code": "0000",
  "info": "success",
  "data": true
}
```

### 6.5 删除草稿 - 正常场景

```bash
POST /api/v1/lock/disable_draft?draftId=100

Expected Response:
{
  "code": "0000",
  "info": "success",
  "data": true
}
```

### 6.6 异常场景测试数据

| 测试场景 | 请求参数 | 期望结果 |
|---------|---------|---------|
| 分配会话 - bizType无效 | bizType="INVALID" | code: "0001", info: "未找到对应的编辑锁服务" |
| 获取锁 - bizType缺失 | bizType=null | code: "0002", info: "bizType不能为空" |
| 获取锁 - bizKey缺失 | bizKey=null | code: "0002", info: "bizKey不能为空" |
| 删除草稿 - draftId不存在 | draftId=99999 | code: "0001", data: false |

---

## 7. 常见问题FAQ

### 7.1 关于会话管理

**Q: sessionId什么时候获取？**

A: 在用户第一次开始编辑操作时获取。获取后应缓存到localStorage或全局状态管理中，后续所有操作复用该sessionId。

**Q: sessionId会过期吗？**

A: 通常不会过期，除非用户登出或清除浏览器缓存。建议在用户登出时调用`localStorage.removeItem('sessionId')`清除。

**Q: 每次操作都要调用allocate_session吗？**

A: ❌ 不需要！这是很多开发者的误区。正确做法是：
```javascript
// ✅ 正确做法
async function getSessionId() {
  let sessionId = localStorage.getItem('sessionId');
  if (!sessionId) {
    sessionId = await allocateSession('CAR_SERIES');
    localStorage.setItem('sessionId', sessionId);
  }
  return sessionId;
}

// ❌ 错误做法
async function editCarSeries() {
  const sessionId = await allocateSession('CAR_SERIES'); // 每次都调用
  // ...
}
```

### 7.2 关于编辑锁

**Q: 什么时候需要获取编辑锁？**

A: 
- ✅ 编辑（更新）数据前
- ✅ 删除数据前
- ❌ 创建新数据时不需要
- ❌ 查询数据时不需要

**Q: 获取锁失败怎么办？**

A: 
1. 检查`data.success`字段
2. 如果为`false`，说明锁被占用
3. 显示`lockedHolderDisplayName`和`expireTime`给用户
4. 用户可以选择：
   - 等待锁释放后重试
   - 联系当前锁持有者
   - 取消操作

**Q: 编辑成功后需要释放锁吗？**

A: ❌ 不需要！编辑成功后会生成草稿，草稿会持有锁。只有在以下情况才释放锁：
- 用户取消编辑（主动调用release_edit_lock）
- 用户删除草稿（自动释放锁）
- 锁超时（自动释放）

**Q: 锁的超时时间（ttl）设置多少合适？**

A:
- 一般编辑：30分钟（默认值）
- 复杂编辑：60分钟
- 快速编辑：10-15分钟

### 7.3 关于草稿管理

**Q: 删除草稿和释放锁有什么区别？**

A:
- **删除草稿**（disable_draft）：
  - 删除草稿数据
  - 自动释放编辑锁
  - 修改内容被丢弃
  - 数据恢复为原值
  
- **释放锁**（release_edit_lock）：
  - 只释放编辑锁
  - 不影响草稿数据
  - 用于取消编辑场景

**Q: 什么时候应该删除草稿？**

A:
- 用户确认不需要这个修改
- 用户想要放弃草稿内容
- 清理冗余的草稿数据

**Q: 删除草稿后，其他用户能立即编辑吗？**

A: ✅ 是的。删除草稿会立即释放编辑锁，其他用户可以立即获取锁并编辑。

### 7.4 错误处理

**Q: 如何判断接口调用是否成功？**

A:
```javascript
const result = await response.json();

// 1. 检查HTTP状态码
if (!response.ok) {
  console.error('HTTP错误:', response.status);
}

// 2. 检查业务状态码
if (result.code !== '0000') {
  console.error('业务错误:', result.info);
}

// 3. 对于编辑锁，还要检查success字段
if (result.data && result.data.success === false) {
  console.warn('锁被占用:', result.data.lockedHolderDisplayName);
}
```

---

## 8. 使用流程图

### 8.1 完整的编辑流程（含锁管理）

```mermaid
sequenceDiagram
    participant User as 用户
    participant FE as 前端
    participant Cache as 缓存
    participant Lock as 锁服务
    participant API as 业务接口
    
    User->>FE: 点击编辑按钮
    
    Note over FE,Cache: 第1步：获取sessionId
    FE->>Cache: 检查localStorage
    
    alt 没有sessionId
        FE->>Lock: POST /allocate_session
        Lock-->>FE: sessionId
        FE->>Cache: 缓存sessionId
    else 已有sessionId
        Cache-->>FE: 返回缓存的sessionId
    end
    
    Note over FE,Lock: 第2步：获取编辑锁
    FE->>Lock: POST /acquire_edit_lock
    
    alt 锁获取失败
        Lock-->>FE: {success:false, lockHolder:"张三"}
        FE-->>User: ⚠️ 该数据正被张三编辑
    else 锁获取成功
        Lock-->>FE: {success:true}
        
        Note over FE,API: 第3步：加载数据并编辑
        FE->>API: 获取数据详情
        API-->>FE: 返回数据
        FE-->>User: 显示编辑表单
        
        User->>FE: 修改并提交
        
        Note over FE,API: 第4步：保存修改
        FE->>API: POST /update
        API-->>FE: {code:"0000"}
        
        Note over API: 生成草稿，保持锁定
        
        FE-->>User: ✅ 保存成功（草稿已生成）
    end
```

### 8.2 取消编辑流程

```mermaid
sequenceDiagram
    participant User as 用户
    participant FE as 前端
    participant Lock as 锁服务
    
    User->>FE: 点击编辑
    FE->>Lock: acquire_edit_lock
    Lock-->>FE: {success:true}
    FE-->>User: 显示编辑表单
    
    User->>FE: 点击取消
    FE->>User: 显示确认对话框
    User->>FE: 确认取消
    
    FE->>Lock: release_edit_lock
    Lock-->>FE: {data:true}
    FE-->>User: 已取消编辑
    
    Note over FE,Lock: 锁已释放，其他用户可编辑
```

### 8.3 删除草稿流程

```mermaid
sequenceDiagram
    participant User as 用户
    participant FE as 前端
    participant Lock as 锁服务
    
    User->>FE: 打开草稿管理
    FE-->>User: 显示草稿列表
    
    User->>FE: 点击删除草稿
    FE->>User: 确认删除？
    User->>FE: 确认
    
    FE->>Lock: POST /disable_draft
    Lock->>Lock: 删除草稿数据
    Lock->>Lock: 释放编辑锁
    Lock-->>FE: {data:true}
    
    FE->>FE: 刷新草稿列表
    FE->>FE: 通知主列表刷新
    FE-->>User: ✅ 草稿已删除，锁已释放
    
    Note over Lock: 其他用户现在可以编辑该数据
```

### 8.4 编辑锁状态机

```mermaid
stateDiagram-v2
    [*] --> 未锁定
    
    未锁定 --> 尝试获取锁: acquire_edit_lock
    
    尝试获取锁 --> 锁定成功: success=true
    尝试获取锁 --> 获取失败: success=false<br/>锁被占用
    
    获取失败 --> [*]: 用户放弃编辑
    
    锁定成功 --> 编辑中: 用户编辑数据
    
    编辑中 --> 未锁定: 取消编辑<br/>release_edit_lock
    编辑中 --> 草稿锁定: 保存成功<br/>生成草稿
    
    草稿锁定 --> 未锁定: 删除草稿<br/>disable_draft
    草稿锁定 --> 未锁定: 锁超时<br/>自动释放
    
    未锁定 --> [*]
    
    note right of 草稿锁定
        草稿已生成
        锁保持持有
        其他用户无法编辑
    end note
```

---

## 附录

### A. 接口清单

| 序号 | 接口名称 | 请求方式 | 接口地址 |
|-----|---------|---------|---------|
| 1 | 分配会话 | POST | /api/v1/lock/allocate_session |
| 2 | 获取编辑锁 | POST | /api/v1/lock/acquire_edit_lock |
| 3 | 释放编辑锁 | POST | /api/v1/lock/release_edit_lock |
| 4 | 删除草稿 | POST | /api/v1/lock/disable_draft |

### B. 前端工具类参考

```javascript
// utils/lockManager.js
export class LockManager {
  // 获取sessionId（带缓存）
  static async getSessionId(bizType = 'CAR_SERIES') {
    let sessionId = localStorage.getItem('sessionId');
    
    if (!sessionId) {
      const response = await fetch(`/api/v1/lock/allocate_session?bizType=${bizType}`, {
        method: 'POST',
        headers: {
          'x-user-name': getCurrentUser()
        }
      });
      const result = await response.json();
      
      if (result.code === '0000') {
        sessionId = result.data;
        localStorage.setItem('sessionId', sessionId);
      }
    }
    
    return sessionId;
  }
  
  // 获取编辑锁
  static async acquireLock(bizType, bizKey, ttl = 30) {
    const response = await fetch('/api/v1/lock/acquire_edit_lock', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'x-user-name': getCurrentUser(),
        'x-session-id': await this.getSessionId(bizType)
      },
      body: JSON.stringify({ bizType, bizKey, ttl })
    });
    
    const result = await response.json();
    
    if (result.code !== '0000') {
      throw new Error(result.info);
    }
    
    return result.data;
  }
  
  // 释放编辑锁
  static async releaseLock(bizType, bizKey) {
    const response = await fetch(
      `/api/v1/lock/release_edit_lock?bizKey=${bizKey}&bizType=${bizType}`,
      {
        method: 'POST',
        headers: {
          'x-user-name': getCurrentUser(),
          'x-session-id': await this.getSessionId(bizType)
        }
      }
    );
    
    const result = await response.json();
    return result.data === true;
  }
  
  // 删除草稿
  static async deleteDraft(draftId) {
    const response = await fetch(`/api/v1/lock/disable_draft?draftId=${draftId}`, {
      method: 'POST',
      headers: {
        'x-user-name': getCurrentUser(),
        'x-session-id': await this.getSessionId()
      }
    });
    
    const result = await response.json();
    return result.data === true;
  }
  
  // 清除sessionId（用户登出时）
  static clearSession() {
    localStorage.removeItem('sessionId');
  }
}
```

### C. 版本历史

| 版本 | 日期 | 修订内容 | 修订人 |
|-----|------|---------|--------|
| v1.0 | 2025-10-24 | 初始版本，包含会话、锁、草稿管理接口 | 开发团队 |

---

**文档结束**

相关文档：
- [车系车型管理接口文档](./CarSeries-Model-API.md)

