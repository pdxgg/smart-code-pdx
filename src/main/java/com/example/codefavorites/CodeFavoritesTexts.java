package com.example.codefavorites;

public final class CodeFavoritesTexts {
    public static final String PLUGIN_NAME = "派大星助手";
    public static final String ADD_ACTION_TEXT = "收藏到派大星助手";
    public static final String USAGE_TUTORIAL = """
            派大星助手：
            1. 选中任意代码，右键收藏到派大星助手。
            2. “变量命名”可用腾讯/有道翻译生成英文变量名，失败后自动本地兜底，如 创建时间 -> createTime。
            3. 右侧“中英翻译”可输入中文翻译英文，输入英文翻译中文。
            4. 选中完整建表 SQL，右键“代码生成”可生成单个代码文件。
            5. “生成全部到收藏夹”可把 Entity、Controller、Service、Mapper 等代码置顶到收藏夹。
            6. “配置导入导出”可加密导出或导入收藏夹、包路径和翻译密钥配置。
            7. 右侧窗口左侧小图标导航可切换代码收藏夹、代码生成包路径配置、翻译工具、配置导入导出、插件使用教程。
            """;
    public static final String USAGE_TUTORIAL_HTML = """
            <html><b>派大星助手</b><br>
            1. 选中代码，右键收藏到派大星助手。<br>
            2. “变量命名”用腾讯/有道翻译生成英文变量名，失败后本地兜底。<br>
            3. 右侧“中英翻译”支持中文转英文、英文转中文。<br>
            4. 选中完整建表 SQL，右键“代码生成”生成代码。<br>
            5. “生成全部到收藏夹”会置顶 Entity、Controller、Service、Mapper 等代码。<br>
            6. “配置导入导出”可加密迁移收藏夹、包路径和翻译密钥配置。<br>
            7. 右侧窗口左侧小图标导航可切换收藏夹、包路径配置、翻译工具、配置迁移和教程。</html>
            """;

    private CodeFavoritesTexts() {
    }
}
