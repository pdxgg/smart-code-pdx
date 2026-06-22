# 派大星助手

`smart-code-pdx` 是一个 IntelliJ IDEA 插件，插件 ID 为 `com.mtl.smartcodepdx`。

它面向日常 Java 开发场景，提供代码片段收藏、基于建表 SQL 的 MyBatis Plus 风格代码生成、变量命名、中英翻译和配置迁移能力。

## 功能

- 代码收藏夹：选中代码后右键 `派大星助手 -> 收藏到派大星助手`，在右侧工具窗口查看、复制、删除或清空收藏。
- 代码生成：选中完整 MySQL `CREATE TABLE` 建表语句后，通过 `派大星助手 -> 代码生成` 生成 Entity、Controller、Service、ServiceImpl、Mapper、Mapper.xml。
- 一键生成到收藏夹：通过 `生成全部到收藏夹` 将一张表对应的全部代码片段置顶到收藏夹。
- 包路径配置：在工具窗口的 `代码生成包路径配置` 页面配置基础包名，默认 `com.example.demo`。
- 变量命名：右键 `派大星助手 -> 变量命名`，输入中文含义生成 lowerCamelCase 英文变量名，例如 `创建时间 -> createTime`。
- 中英翻译：在工具窗口的 `翻译工具` 页面输入中文翻译成英文，输入英文翻译成中文。
- 翻译多环境：支持配置多套腾讯翻译和有道翻译密钥，腾讯优先，失败或超时后自动切换有道。
- 配置导入导出：通过 `配置导入导出` 页面加密导出或导入代码收藏夹、包路径和翻译密钥配置。
- 插件教程：工具窗口左侧小图标导航提供 `插件使用教程` 页面。

## 工具窗口

右侧 `派大星助手` 工具窗口采用左侧小图标导航，默认打开 `代码收藏夹`：

- `代码收藏夹`
- `代码生成包路径配置`
- `翻译工具`
- `配置导入导出`
- `插件使用教程`

## 使用教程截图：
![img.png](img.png)
接着右键触发接口功能：
![img_2.png](img_2.png)
之后基于此单表，生成三层架构代码：controller、service、mapper 等代码（Mybatis Plus的结构）
![img_3.png](img_3.png)



## 代码生成规则

- 表名、字段名使用下划线转驼峰，例如 `create_time -> createTime`。
- Entity 默认命名为 `UserEntity`。
- 默认基础包名为 `com.example.demo`，可在 `代码生成包路径配置` 页面修改。
- Controller、Service、ServiceImpl 默认包含分页查询、列表查询、详情、新增、修改、删除方法。
- 时间类型统一使用 `java.util.Date`。
- `tinyint` 使用 `Integer`。
- `json` 使用 `String`。

## 开发环境

- Java 21
- IntelliJ IDEA 2025.2+
- Gradle Wrapper
- IntelliJ Platform Gradle Plugin 2.16.0

## 本地运行

复制示例配置：

```bash
cp gradle.properties.example gradle.properties
```

然后修改 `gradle.properties`：

```properties
localIdeaPath=/Applications/IntelliJ IDEA.app
org.gradle.java.home=/path/to/jdk-21
```

启动开发用 IDEA：

```bash
./gradlew runIde
```

## 构建

```bash
./gradlew build
```

打包插件：

```bash
./gradlew buildPlugin
```

安装包会生成在：

```text
build/distributions/
```

## 发布信息

- 当前版本：`0.1.2`
- 插件 ID：`com.mtl.smartcodepdx`
- 插件商店展示名：`smart-code-pdx`
- 工具窗口中文名：`派大星助手`
- License：MIT

## 安全说明

翻译密钥配置会保存在当前项目的插件配置中。不要将 `.idea/codeFavorites.xml` 或其他本地配置文件提交到公开仓库。

导出的 `.pdxconfig` 文件包含翻译平台密钥，虽然会使用你设置的密码加密，仍需要妥善保存。忘记导出密码后无法恢复配置内容。

本仓库的 `.gitignore` 默认忽略 `.idea/`、`build/`、`.gradle/`、`.intellijPlatform/` 和 `gradle.properties`。

## 主要代码入口

- `AddSelectedCodeAction`：编辑器右键收藏入口。
- `CodeFavoritesService`：项目级持久化服务。
- `CodeFavoritesPanel`：右侧工具窗口 UI。
- `CreateTableSqlParser`：建表 SQL 解析。
- `MyBatisPlusCodeGenerator`：MyBatis Plus 风格代码生成。
- `VariableNameDialog`：变量命名弹窗。
- `TranslationService`：腾讯/有道翻译调用与兜底。
- `ConfigTransferService`：加密配置导入导出。

## License

MIT
