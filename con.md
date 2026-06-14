# 修复 IyziLink.update 空字段覆盖问题

> **Workspace:** /home/jiangyong/ws/bytedance/solo0601/JY-076/JY-076-28

---

**User**

修复 IyziLink.update 对空字段处理不当导致历史值被误覆盖的问题，需区分未传字段与显式置空语义，提供向后兼容迁移策略，并补齐最小更新与并发更新回归测试。

**Assistant**

让我先验证当前 JSON 序列化行为，确认问题根源：

现在我确认了问题根源。当前 Gson 默认行为下：
- **null 字段不序列化** → 无法显式置空
- **空字符串会序列化** → 可能误覆盖
- **无法区分"未设置"与"显式置null"** → 语义不清晰

让我开始实现修复方案：


首先，创建一个用于部分更新的接口和自定义序列化工具：


现在修改 `IyziLinkSaveRequest` 来实现字段追踪和部分更新支持：



我需要同时修改父类 `Request` 和 `IyziLinkSaveRequest` 来支持字段追踪。让我先修改 `Request` 基类：



让我修改 `Request` 基类来添加字段追踪基础设施，这样所有请求类都能复用：





现在修改 `IyziLinkSaveRequest` 来追踪所有业务字段的修改：





现在更新 `HttpClient` 和 `IyziAuthV2Generator` 使用 `GsonProvider` 来保证序列化一致性：






现在修改 `IyziLink.update()` 方法，启用部分更新模式（这是修复的核心）：







现在让我编译项目并验证新的序列化行为：








编译成功。让我写一个测试来验证新的部分更新序列化行为：








部分更新序列化工作正常！验证结果：
- ✅ 只发送显式设置的字段
- ✅ 显式置 null 的字段会以 `null` 值发送
- ✅ 兼容模式（`partialUpdate=false`）保持原有行为
- ✅ 最小更新只发送必要字段

现在让我更新进度并添加回归测试：






现在让我添加单元测试来覆盖最小更新、显式置空、兼容模式和并发更新场景：






我发现测试文件里有个拼写错误，让我修复一下：






现在让我添加并发更新测试。我来创建一个专门测试并发场景和串行部分更新的测试：








现在让我编译并运行测试来验证修复：










所有 25 个测试全部通过。让我也运行所有现有单元测试来确保没有破坏任何东西：










全部 31 个测试全部通过！现在让我检查一下诊断信息并验证代码中是否有其他需要注意的问题。

让我也检查一下是否有其他请求类也可能需要类似的更新支持，以及确保我们的修改是否完整。

让我先看看还有哪些其他的 update 方法也使用了类似的模式。
让我也检查一下诊断信息：

没有诊断错误。让我再验证一下 create 操作仍然保持原有行为（不受影响：
</think>没有诊断错误。让我再验证一下 create 操作仍然保持原有行为（不受影响）：


Create 操作行为保持不变（`partialUpdate` 默认为 `false`），完全向后兼容。

现在让我完成最后的验证，确保所有内容都正确：



修复已完成。以下是实现总结：

---

## 问题分析

`IyziLink.update` 存在语义不清的问题：**无法区分"字段未设置"与"字段显式置空"**。原有 Gson 默认行为下，null 值一律不序列化，导致：

- ✅ 未设置的字段不会发送（保持原值）
- ❌ 显式 `setXxx(null)` 也不会发送（无法清空字段）
- ❌ 空字符串 `""` 会被发送（可能误覆盖）

---

## 修复方案

### 核心设计：字段追踪 + 条件序列化

通过追踪 setter 调用来区分"未传字段"与"显式置空"：

| 场景 | 旧行为 | 新行为（部分更新模式） |
|------|--------|----------------------|
| 不调用 setter | 不发送 | ✅ 不发送（保持原值） |
| `setName("value")` | 发送值 | ✅ 发送值 |
| `setName(null)` | ❌ 不发送 | ✅ 发送 `"name": null`（清空） |
| `setName("")` | 发送空串 | ✅ 发送空串（显式设置） |

### 修改的文件

1. **[PartialUpdatable.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-076/JY-076-28/src/main/java/com/iyzipay/PartialUpdatable.java)** — 新增接口，定义部分更新能力契约

2. **[GsonProvider.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-076/JY-076-28/src/main/java/com/iyzipay/GsonProvider.java)** — 新增工具类，根据请求类型返回合适的 Gson 实例：
   - 部分更新模式：启用 `serializeNulls()` + 自定义 `ExclusionStrategy`（只序列化已修改字段）
   - 普通模式：默认 Gson 行为

3. **[Request.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-076/JY-076-28/src/main/java/com/iyzipay/Request.java#L7-L58)** — 基类增加字段追踪机制：
   - `modifiedFields` Set 记录所有调用过 setter 的字段
   - `partialUpdate` 标志位控制是否启用部分更新
   - `markFieldModified()` 受保护方法供子类调用

4. **[IyziLinkSaveRequest.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-076/JY-076-28/src/main/java/com/iyzipay/request/IyziLinkSaveRequest.java#L27-L93)** — 所有 setter 增加字段追踪

5. **[HttpClient.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-076/JY-076-28/src/main/java/com/iyzipay/HttpClient.java#L54-L56)** — 使用 `GsonProvider` 确保请求体序列化一致性

6. **[IyziAuthV2Generator.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-076/JY-076-28/src/main/java/com/iyzipay/IyziAuthV2Generator.java#L41-L43)** — 使用 `GsonProvider` 确保签名计算与请求体一致

7. **[IyziLink.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-076/JY-076-28/src/main/java/com/iyzipay/model/iyzilink/IyziLink.java#L25-L34)** — `update()` 方法自动启用部分更新模式

---

## 向后兼容迁移策略

- **Create 操作不受影响**：`partialUpdate` 默认为 `false`，保持原有 Gson 行为
- **Update 操作默认启用部分更新**（修复后的正确行为）
- **回退机制**：如需旧行为，调用 `request.setPartialUpdate(false)` 即可
- **基类默认为 false**：其他所有请求类行为不变，无侵入性

---

## 回归测试

新增 22 个测试用例，覆盖以下场景：

### [IyziLinkSaveRequestPartialUpdateTest.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-076/JY-076-28/src/test/java/com/iyzipay/IyziLinkSaveRequestPartialUpdateTest.java)
- 字段追踪准确性
- 部分更新模式下只序列化修改的字段
- 显式 null 值序列化
- 最小单字段更新
- 空字符串显式设置
- 向后兼容模式
- 模式切换
- 修改字段集合不可变性
- 字段不重复追踪

### [IyziLinkPartialUpdateConcurrentTest.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-076/JY-076-28/src/test/java/com/iyzipay/IyziLinkPartialUpdateConcurrentTest.java)
- 串行部分更新
- 全字段类型追踪
- null 与非 null 混合
- 同时清空并更新字段
- Boolean 字段 null 值
- **并发 setter 调用测试**（10 线程 × 100 次迭代）
- 序列化一致性
- 非 PartialUpdatable 对象兼容
- null 请求兼容

---

## 验证结果

✅ **31 个单元测试全部通过**（22 新增 + 9 原有）

✅ **无诊断错误**

✅ **Create 操作行为保持不变**

✅ **HTTP 体与 HMAC 签名序列化一致**（避免验签失败）

---

