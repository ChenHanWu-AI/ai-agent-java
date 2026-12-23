# JAgentFlow
首先我先声明这个只是一个毕业设计级别的agent系统，是为了完成毕业设计全自研的一套还算能用的agent，在现在时代背景下已经没有继续维护下的价值

这个项目是我为了我毕业设计手敲的一个agent系统 Java Agent。它能把一句话拆成多个任务，调用外卖系统的接口，帮用户完成点餐。

> **项目已停止维护。** 现在，可供选择的 Agent 框架和工具已经很丰富了。我决定把项目保留在这里，记录当时从零设计、实现一个 Agent 的过程。

## 为什么要写这个项目

做毕业设计时，我的课题是智能外卖系统，所以我想让用户在聊天框里说一句“帮我把宫保鸡丁加到购物车，再看看车里都有啥”，系统就能自己查菜品、加购物车，最后把购物车里的东西列出来从而体现智能所在。

那时 Claude Code 的源码还没泄露，我用 LangChain 时只做到了单次工具调用他不能够完成吧宫保鸡丁加入购物车并且付款这个连续的操作，市面上也没找到能直接接入我的外卖系统的agent框架。既然毕业设计做的就是智能外卖，我索性自己动手写一个。

从让模型拆解任务，到决定哪些操作可以同时执行、哪些必须等上一步完成，再到把每一步接到外卖接口上，整套流程都是我自己设计的，代码也是我一行一行手敲出来的。

## 主要功能

- **对话点餐**　接入 Raj-main 外卖后端后，可以查菜品和套餐、操作购物车、管理收货地址、提交订单，也可以按最近的订单再来一单。
- **任务编排**　用大模型把一句话拆成多个任务。互不依赖的任务可以并行执行，有先后顺序的操作则按依赖执行。
- **实时反馈**　通过 WebSocket 在聊天页显示每一步的执行进度、结果和错误信息。
- **工具扩展**　给 Java 方法加上 `@JTool` 注解，系统会自动扫描并注册，供模型选择调用。

## 一句话是怎么执行的

> 帮我把宫保鸡丁加到购物车，再看看车里都有啥。

这里的关键是“再”字。如果加购和查询同时发出去，用户看到的可能还是加购前的购物车。所以我把工具的选择交给模型，把执行顺序交给 Java 程序控制。

1. **接收指令**　用户先在浏览器登录 Raj-main。聊天页通过 WebSocket 连接 `/api/control`，服务端在握手时保存外卖会话信息。
2. **生成任务**　`ToolRegistry` 在启动时扫描带有 `@JTool` 的方法。`TaskParser` 把工具名称、参数说明和用户指令交给 DeepSeek，一次生成整组任务。如果返回空数组，聊天页会提示用户换个说法。
3. **安排顺序**　`WebSocketHandler` 把 JSON 解析成任务列表，补入外卖会话和接口地址，再用 `CompletableFuture` 安排执行。没有依赖的任务可以并行，这里的第二个任务要等第一个结束。
4. **调用接口**　`ToolExecutor` 按工具名找到 Java 方法，通过反射调用。`addToShoppingCart` 先按菜名查找菜品 ID，再请求 `POST /shoppingCart/add`。`getCart` 随后请求 `GET /shoppingCart/list`，读取更新后的购物车。
5. **返回结果**　每个任务开始和结束时，服务端都会通过 WebSocket 向聊天页推送消息。用户可以直接看到加购结果和购物车明细。

上面这句话对应的任务列表示例如下。第二个任务的 `dependsOn` 里写着 `t1`，这就把“再”字变成了程序能执行的顺序。

```json
[
  {
    "id": "t1",
    "toolName": "addToShoppingCart",
    "args": { "name": "宫保鸡丁", "amount": 1 },
    "dependsOn": []
  },
  {
    "id": "t2",
    "toolName": "getCart",
    "args": {},
    "dependsOn": ["t1"]
  }
]
```

## 系统架构

### 当前实现

```mermaid
flowchart TD
    UI["浏览器聊天页"] -->|自然语言指令| WS["WebSocketHandler<br/>接收指令并读取会话上下文"]
    subgraph Planning["任务规划"]
        Registry["ToolRegistry<br/>扫描 @JTool 并注册方法"] -->|工具清单与参数说明| Parser["TaskParser"]
        Parser -->|通过 LangChain4j 请求任务计划| Model["DeepSeek"]
        Model -->|JSON 数组| Tasks{"有匹配的任务吗？"}
    end
    WS --> Parser
    Tasks -->|否| Retry["提示用户换个说法"]
    Tasks -->|是| Context["补入 Raj 会话和接口地址"]
    subgraph Scheduling["任务调度 · CompletableFuture"]
        Context --> Dep{"有前置任务吗？"}
        Dep -->|无| Async["异步执行，可与其他任务并行"]
        Dep -->|有| Wait["等待首个前置任务结束"]
    end
    Async --> Executor["ToolExecutor<br/>按工具名查找并反射调用"]
    Wait --> Executor
    Registry -.->|方法映射| Executor
    Executor --> Tools["RajTools<br/>菜品 · 购物车 · 地址 · 订单"]
    Tools --> HTTP["RajHttpHelper"]
    HTTP -->|HTTP 请求| Raj["Raj-main 外卖后端"]
    Raj -->|接口响应| Result["工具返回执行结果"]
    Executor -.->|开始执行| Push
    Result --> Push["WebSocket 消息推送"]
    Retry --> Push
    Push --> View["聊天页显示进度、结果或错误"]
```

**调度限制**　当前版本只等待 `dependsOn` 中的第一个任务，且该任务必须排在当前任务之前。前一步返回业务错误时，后续任务仍可能执行。因此，“所有任务执行完毕”只表示执行结束，是否加购或下单成功要看对应接口的返回结果。

### 最初的架构设计

最初我想解决两个问题。工具越来越多时，怎么让模型只看和指令有关的工具？模型选错工具或漏掉参数时，怎么在调用外卖接口前发现问题？下面保留了当时的设计，其中向量检索、独立校验和自动重试都停留在设计阶段。

```mermaid
flowchart TD
    Input["用户指令"] --> Prep["指令预处理<br/>识别意图，拆分子任务"]
    Prep --> Search["语义检索<br/>按相关性选出候选工具"]
    Index[("工具向量库")] --> Search
    Search --> Plan["模型规划<br/>结合原始指令和候选工具生成任务 JSON"]
    Plan --> Check{"格式、参数、工具和依赖关系<br/>是否符合用户意图？"}
    Check -->|不通过| Feedback["列出问题，反馈给预处理器"]
    Feedback -.-> Prep
    Check -->|通过| DAG["构建任务依赖图 DAG"]
    DAG --> Batch["并行执行就绪任务"]
    Batch --> Done{"所有任务都已完成？"}
    Done -->|否| Next["更新依赖状态，找出下一批任务"]
    Next --> Batch
    Done -->|是| Output["汇总结果并返回给用户"]
```
