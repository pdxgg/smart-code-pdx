package com.example.codefavorites.naming;

import com.example.codefavorites.CodeFavoritesService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.Nullable;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.datatransfer.StringSelection;
import java.util.concurrent.CompletableFuture;

public class VariableNameDialog extends DialogWrapper {
    private final Project project;
    private final Editor editor;
    private final CodeFavoritesService settings;
    private final JBTextField chineseInput = new JBTextField();
    private final JBTextField englishText = new JBTextField();
    private final JBTextField generatedName = new JBTextField();
    private final JLabel statusLabel = new JLabel("输入中文含义后点击生成变量名。");
    private JButton generateButton;
    private JButton copyButton;
    private JButton insertButton;

    public VariableNameDialog(@Nullable Project project, @Nullable Editor editor, String initialText) {
        super(project);
        this.project = project;
        this.editor = editor;
        this.settings = project == null ? null : CodeFavoritesService.getInstance(project);
        setTitle("变量命名");
        setOKButtonText("关闭");
        chineseInput.setText(initialText == null ? "" : initialText.trim());
        englishText.setEditable(false);
        generatedName.setEditable(false);
        init();
    }

    @Override
    protected @Nullable JComponent createCenterPanel() {
        JPanel root = new JPanel(new BorderLayout(JBUI.scale(8), JBUI.scale(8)));
        root.setBorder(JBUI.Borders.empty(8));

        JPanel center = new JPanel(new BorderLayout(JBUI.scale(8), JBUI.scale(8)));
        center.add(createNamePanel(), BorderLayout.NORTH);
        center.add(createCurrentProfilePanel(), BorderLayout.CENTER);

        root.add(center, BorderLayout.CENTER);
        root.add(createActionPanel(), BorderLayout.SOUTH);
        root.setPreferredSize(JBUI.size(620, 210));
        return root;
    }

    @Override
    public @Nullable JComponent getPreferredFocusedComponent() {
        return chineseInput;
    }

    private JPanel createNamePanel() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(0, 0, JBUI.scale(8), JBUI.scale(8));
        form.add(new JLabel("中文含义"), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, JBUI.scale(8), 0);
        form.add(chineseInput, constraints);

        constraints.gridx = 0;
        constraints.gridy = 1;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        constraints.insets = new Insets(0, 0, JBUI.scale(8), JBUI.scale(8));
        form.add(new JLabel("英文翻译"), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, JBUI.scale(8), 0);
        form.add(englishText, constraints);

        constraints.gridx = 0;
        constraints.gridy = 2;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        constraints.insets = new Insets(0, 0, 0, JBUI.scale(8));
        form.add(new JLabel("变量名"), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, 0, 0);
        form.add(generatedName, constraints);

        return form;
    }

    private JPanel createCurrentProfilePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(JBUI.Borders.emptyTop(6));
        JLabel label = new JLabel(currentProfileText());
        label.setForeground(JBColor.GRAY);
        panel.add(label, BorderLayout.WEST);
        return panel;
    }

    private JPanel createActionPanel() {
        generateButton = new JButton("生成变量名");
        generateButton.addActionListener(event -> generateVariableName());

        copyButton = new JButton("复制变量名");
        copyButton.addActionListener(event -> copyGeneratedName());

        insertButton = new JButton("替换选中/插入光标");
        insertButton.setEnabled(project != null && editor != null);
        insertButton.addActionListener(event -> insertGeneratedName());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, JBUI.scale(6), 0));
        buttons.add(generateButton);
        buttons.add(copyButton);
        buttons.add(insertButton);

        statusLabel.setForeground(JBColor.GRAY);

        JPanel actions = new JPanel(new BorderLayout(JBUI.scale(8), JBUI.scale(8)));
        actions.add(buttons, BorderLayout.NORTH);
        actions.add(statusLabel, BorderLayout.SOUTH);
        return actions;
    }

    private void generateVariableName() {
        String chinese = chineseInput.getText().trim();
        if (chinese.isBlank()) {
            showStatus("请输入变量中文含义。");
            return;
        }

        setWorking(true);
        CompletableFuture
                .supplyAsync(() -> generateName(chinese))
                .whenComplete((result, throwable) -> ApplicationManager.getApplication().invokeLater(() -> {
                    setWorking(false);
                    if (throwable != null) {
                        String name = VariableNameGenerator.generate(chinese);
                        updateResult("", name, "生成失败，已尝试本地词典兜底：" + throwable.getMessage());
                        return;
                    }
                    updateResult(result.englishText(), result.variableName(), result.message());
                }));
    }

    private GeneratedVariableName generateName(String chinese) {
        if (settings != null && settings.isRemoteTranslationEnabled()) {
            try {
                TranslationResult translated = VariableNameTranslationService.translate(chinese, settings);
                String variableName = VariableNameGenerator.generate(translated.englishText());
                if (variableName.isBlank()) {
                    variableName = VariableNameGenerator.generate(chinese);
                }
                return new GeneratedVariableName(
                        translated.englishText(),
                        variableName,
                        "已使用" + translated.providerName() + "生成，并复制到粘贴板。"
                );
            } catch (TranslationException exception) {
                String variableName = VariableNameGenerator.generate(chinese);
                return new GeneratedVariableName(
                        "",
                        variableName,
                        "远程翻译不可用，已使用本地词典兜底：" + exception.getMessage()
                );
            }
        }

        String variableName = VariableNameGenerator.generate(chinese);
        return new GeneratedVariableName("", variableName, "已使用本地词典生成，并复制到粘贴板。");
    }

    private void updateResult(String translatedText, String variableName, String message) {
        englishText.setText(translatedText);
        generatedName.setText(variableName);
        if (!variableName.isBlank()) {
            CopyPasteManager.getInstance().setContents(new StringSelection(variableName));
        }
        showStatus(variableName.isBlank() ? "未能生成变量名，请调整中文描述。" : message);
    }

    private void copyGeneratedName() {
        String name = generatedName.getText().trim();
        if (name.isBlank()) {
            showStatus("当前没有可复制的变量名。");
            return;
        }
        CopyPasteManager.getInstance().setContents(new StringSelection(name));
        showStatus("变量名已复制到粘贴板。");
    }

    private void insertGeneratedName() {
        String name = generatedName.getText().trim();
        if (name.isBlank()) {
            showStatus("当前没有可插入的变量名。");
            return;
        }
        if (project == null || editor == null) {
            showStatus("当前没有可写入的编辑器。");
            return;
        }

        WriteCommandAction.runWriteCommandAction(project, () -> {
            if (editor.getSelectionModel().hasSelection()) {
                editor.getDocument().replaceString(
                        editor.getSelectionModel().getSelectionStart(),
                        editor.getSelectionModel().getSelectionEnd(),
                        name
                );
                editor.getSelectionModel().removeSelection();
            } else {
                editor.getDocument().insertString(editor.getCaretModel().getOffset(), name);
            }
        });
        showStatus("变量名已写入编辑器。");
    }

    private void setWorking(boolean working) {
        generateButton.setEnabled(!working);
        copyButton.setEnabled(!working);
        insertButton.setEnabled(!working && project != null && editor != null);
        generateButton.setText(working ? "生成中..." : "生成变量名");
        showStatus(working ? "正在调用翻译接口，腾讯失败或超时会自动切到有道。" : statusLabel.getText());
    }

    private String currentProfileText() {
        if (settings == null) {
            return "当前没有项目上下文，将只使用本地词典。";
        }
        CodeFavoritesService.TranslationProfile profile = settings.getActiveTranslationProfile();
        String status = profile.remoteTranslationEnabled ? "远程翻译启用" : "本地词典";
        return "当前翻译环境：" + profile.name + "（" + status + "）。可在右侧“派大星助手”窗口的“翻译配置”中维护多套密钥。";
    }

    private void showStatus(String message) {
        statusLabel.setText(message);
    }

    private record GeneratedVariableName(String englishText, String variableName, String message) {
    }
}
