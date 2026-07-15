# Spring Boot 核心启动流程
这是一个专门用于 Debug Spring Boot 启动源码的最小非 Web 项目。它固定使用 Java 17、Spring Boot 3.5.16 和 Gradle 8.14.3，不包含 Tomcat、MVC、数据库或业务接口。

目标不是背调用链，而是每到一个阶段都回答四个问题：**现在有什么对象、状态发生了什么变化、为什么需要这一层抽象、这种设计还能用在哪里。**

## 1. 先运行起来

Windows PowerShell：

```powershell
.\gradlew.bat test
.\gradlew.bat bootRun
```

启动后重点看两段输出：

- `[lifecycle]`：Spring Boot 生命周期事件顺序。
- `Startup probe`：最终配置值、类型绑定结果及 `PropertySource` 顺序。

项目中的观察代码只读框架状态：

- `SpringbootStudyApplication`：显式构造 `SpringApplication`，强制 `WebApplicationType.NONE`。
- `StartupLifecycleListener`：监听启动事件，展示观察者模式。
- `StartupProbe`：在 `ApplicationRunner` 阶段读取 Environment 和配置对象。
- `StudyProperties`：把松散的外部配置绑定为类型安全对象。

## 2. 为什么需要 Environment

如果没有 `Environment`，读取配置的代码会散落成这样：这里读环境变量，那里解析 YAML，另一处检查 JVM 参数。每增加一种配置来源，所有使用配置的地方都可能修改，而且没人能一致地回答“冲突时谁覆盖谁”。

Spring 的处理方式是把问题拆成两层：

```text
命令行 / JVM 参数 / OS 环境变量 / YAML / 自定义来源
                         │
                         ▼
          有顺序的 PropertySource 集合
                         │
                         ▼
                   Environment
                         │
             ┌───────────┴───────────┐
             ▼                       ▼
  environment.getProperty()   @ConfigurationProperties
```

`Environment` 不是把所有配置提前复制进一个大 Map。每个来源仍是独立的 `PropertySource`，`Environment` 按顺序查询，第一个命中的值获胜。于是：

- 使用方只依赖统一的查询、类型转换和 Profile API，不关心值来自哪里。
- 配置来源可以独立增加或替换；相同程序可运行在本地、测试、容器和生产环境。
- 覆盖规则由 `PropertySource` 顺序表达，不需要在业务代码中写大量 `if/else`。
- `Binder` 可以在统一配置视图之上完成 relaxed binding、嵌套对象和类型转换。

在本项目的常见来源中，可先记住简化后的优先级：

```text
命令行参数 > JVM System Property > OS 环境变量 > Profile YAML > 默认 YAML
```

实际完整规则还包含测试属性、`SPRING_APPLICATION_JSON`、默认属性等。不要先背完整列表，直接在 `StartupProbe` 输出的 `PropertySources` 中观察当前进程的真实顺序。

## 3. IntelliJ IDEA 调试准备

1. 用 IntelliJ IDEA 打开本目录中的 `build.gradle`，选择 Java 17。
2. 等待 Gradle 同步完成。在 Gradle 设置中勾选下载 Sources，或进入 Spring 类后点击 `Download Sources`。
3. 打开 `SpringbootStudyApplication.main`，以 Debug 方式运行。
4. 使用 `Ctrl+N` 搜索下文的类，使用 `Ctrl+Alt+B` 进入实现，使用 `Alt+F7` 查看调用位置。
5. 第一次不要使用方法断点或在循环内部打断点；普通行断点开销更小，也更容易保持调用链清晰。

建议给每个断点加分组，例如 `01-entry`、`02-env`、`03-context`，学完一组就禁用，避免一次停几十次。

## 4. 按阶段 Debug

### 阶段一：启动入口

- **入口方法**：`SpringApplication.run(String...)`。
- **关键对象**：`SpringApplication`、`BootstrapContext`、`SpringApplicationRunListeners`、`ApplicationArguments`。
- **状态变化**：准备启动计时和 bootstrap context，发布 starting 事件，解析命令行参数。
- **设计动机**：用一个稳定入口编排启动过程，同时把初始化器、监听器等扩展点留给外部组件。
- **设计思路**：门面、工厂、SPI、观察者。
- **先别陷进去**：日志系统、Banner 细节、所有 listener 的具体实现。
- **完成标志**：能说明 `new SpringApplication(...)` 构造阶段与 `run(...)` 执行阶段分别做什么。

建议断点：

```text
SpringbootStudyApplication.main
SpringApplication.<init>
SpringApplication.run(String...)
SpringApplication.getRunListeners
```

注意：本项目显式设置 `WebApplicationType.NONE`。可以查看 `SpringApplication` 构造器中的推断逻辑，但这里最终不会创建 Web Context。

### 阶段二：Environment 与 Config Data

- **入口方法**：`SpringApplication.prepareEnvironment`。
- **关键对象**：`ConfigurableEnvironment`、`MutablePropertySources`、`PropertySource`、`ConfigDataEnvironmentPostProcessor`、`Binder`。
- **状态变化**：创建 Environment，加入基础配置源，加载 YAML/Profile 配置，再按优先级组成统一视图。
- **设计动机**：分离配置的提供者与消费者，并用顺序统一表达覆盖关系。
- **设计思路**：策略、组合、适配器、按序查找的责任链思想。
- **先别陷进去**：YAML 每个 token 的解析、资源路径通配细节、所有 relaxed-binding 规则。
- **完成标志**：能在 `propertySources` 中指出命令行、系统属性、环境变量、两个 YAML 的相对位置，并预测最终值。

建议断点：

```text
SpringApplication.prepareEnvironment
EnvironmentPostProcessorApplicationListener.onApplicationEvent
ConfigDataEnvironmentPostProcessor.postProcessEnvironment
ConfigDataEnvironment.processAndApply
MutablePropertySources.addFirst / addLast / addBefore
```

到 `ApplicationEnvironmentPreparedEvent` 时暂停，查看：

```text
event.environment.propertySources
event.environment.getProperty("study.message")
event.environment.activeProfiles
```

然后到 `StartupProbe.run` 对比 `Environment#getProperty` 与 `StudyProperties`。前者是按 key 查询，后者是 Binder 创建的类型安全快照；二者消费的是同一套 Environment。

### 阶段三：创建并准备 ApplicationContext

- **入口方法**：`SpringApplication.createApplicationContext`、`prepareContext`。
- **关键对象**：`ApplicationContextFactory`、`AnnotationConfigApplicationContext`、`DefaultListableBeanFactory`、主配置类 BeanDefinition。
- **状态变化**：创建空 Context，将 Environment、initializer、listener 和主配置类接入容器，但普通单例尚未全部实例化。
- **设计动机**：把“选择哪种容器”“向容器注册定义”“真正刷新容器”拆开，使启动方式可以替换和扩展。
- **设计思路**：抽象工厂、注册表、事件驱动。
- **先别陷进去**：此时逐个查看所有 BeanDefinition；先只找主配置类和基础设施 Bean。
- **完成标志**：能区分 BeanDefinition 已注册与 Bean 实例已创建。

建议断点：

```text
SpringApplication.createApplicationContext
SpringApplication.prepareContext
BeanDefinitionLoader.load
AnnotatedBeanDefinitionReader.register
```

### 阶段四：refresh 与 BeanFactory

- **入口方法**：`AbstractApplicationContext.refresh`。
- **关键对象**：`DefaultListableBeanFactory`、`BeanFactoryPostProcessor`、`BeanPostProcessor`、单例池。
- **状态变化**：处理 BeanDefinition、注册 BeanPostProcessor、初始化事件广播器，最后创建剩余非懒加载单例。
- **设计动机**：以固定骨架组织容器刷新，同时允许扩展点在 Bean 实例化前后参与处理。
- **设计思路**：模板方法、IoC、后置处理器、代理。
- **先别陷进去**：第一次不要进入每个 Bean 的 `doGetBean`；选择 `StudyProperties` 或 `StartupProbe` 跟一个完整创建过程即可。
- **完成标志**：能说明 BeanFactoryPostProcessor 修改“定义”，BeanPostProcessor 处理“实例”。

建议按顺序断点：

```text
AbstractApplicationContext.refresh
PostProcessorRegistrationDelegate.invokeBeanFactoryPostProcessors
PostProcessorRegistrationDelegate.registerBeanPostProcessors
AbstractApplicationContext.finishBeanFactoryInitialization
DefaultListableBeanFactory.preInstantiateSingleton
AbstractAutowireCapableBeanFactory.doCreateBean
```

### 阶段五：自动配置

- **入口方法**：`AutoConfigurationImportSelector.selectImports`、`getAutoConfigurationEntry`。
- **关键对象**：自动配置候选类、`AutoConfigurationMetadata`、条件注解、`ConditionEvaluationReport`。
- **状态变化**：加载候选配置，应用排除项和条件过滤，去重排序后把成立的配置作为 BeanDefinition 导入。
- **设计动机**：框架提供合理默认值，但只有 classpath、配置和已有 Bean 满足条件时才生效；用户自己的 Bean 可以让默认配置后退。
- **设计思路**：约定优于配置、条件装配、SPI、策略。
- **先别陷进去**：不要第一次就逐个分析全部自动配置；从报告中挑一个 positive match 和一个 negative match。
- **完成标志**：能依据条件报告解释某个自动配置为何生效或未生效。

运行条件报告：

```powershell
.\gradlew.bat bootRun --args="--debug"
```

建议断点：

```text
AutoConfigurationImportSelector.selectImports
AutoConfigurationImportSelector.getAutoConfigurationEntry
SpringBootCondition.matches
ConditionEvaluationReport.recordConditionEvaluation
```

### 阶段六：Runner 与启动完成

- **入口方法**：`SpringApplication.callRunners`。
- **关键对象**：`ApplicationRunner`、`CommandLineRunner`、`ApplicationStartedEvent`、`ApplicationReadyEvent`。
- **状态变化**：Context 已 refresh，先发布 started，再按顺序调用 Runner，全部成功后发布 ready；Runner 抛异常则进入 failed 路径。
- **设计动机**：提供“容器已可用但应用尚未宣告 Ready”的初始化窗口。
- **设计思路**：回调、排序策略、观察者。
- **先别陷进去**：关闭钩子和可用性状态的全部细节。
- **完成标志**：能解释为什么 `StartupProbe` 可以注入 Bean，以及 started 与 ready 之间可以放什么工作。

`ApplicationRunner` 接收解析后的 `ApplicationArguments`，适合读取 option/non-option 参数；`CommandLineRunner` 接收原始 `String[]`。二者都会被排序后调用。

建议断点：

```text
SpringApplication.callRunners
StartupProbe.run
SpringApplicationRunListeners.started
SpringApplicationRunListeners.ready
SpringApplicationRunListeners.failed
```

## 5. 配置覆盖实验

每次只改变一个来源，先预测结果，再运行并看 `PropertySources`。

默认 YAML：

```powershell
.\gradlew.bat bootRun
```

Profile YAML：

```powershell
.\gradlew.bat bootRun --args="--spring.profiles.active=local"
```

OS 环境变量。Spring 会把 `STUDY_MESSAGE` 适配为 `study.message`：

```powershell
$env:STUDY_MESSAGE = 'from-environment'
.\gradlew.bat bootRun
Remove-Item Env:STUDY_MESSAGE
```

JVM System Property：

```powershell
$env:JAVA_TOOL_OPTIONS = '-Dstudy.message=from-system-property'
.\gradlew.bat bootRun
Remove-Item Env:JAVA_TOOL_OPTIONS
```

命令行参数：

```powershell
.\gradlew.bat bootRun --args="--study.message=from-command-line"
```

组合验证命令行覆盖环境变量：

```powershell
$env:STUDY_MESSAGE = 'from-environment'
.\gradlew.bat bootRun --args="--study.message=from-command-line"
Remove-Item Env:STUDY_MESSAGE
```

## 6. 验证与下一步

```powershell
.\gradlew.bat clean test
```

测试会验证：非 Web Context、Runner 调用、主要生命周期事件、默认绑定、Profile 覆盖、命令行覆盖以及 `--debug` 条件报告。

建议为每个阶段写一页自己的笔记，只保留：一张调用链、三个关键对象、一个状态变化、一个设计动机。完成核心链路后，再单独加入 `spring-boot-starter-web`，比较 `ServletWebServerApplicationContext.onRefresh` 如何创建内嵌服务器；不要把两条链路混在第一轮里。
