package com.example.codefavorites.naming;

import com.example.codefavorites.CodeFavoritesService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.Nullable;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.datatransfer.StringSelection;
import java.util.concurrent.CompletableFuture;

public class BilingualTranslationDialog extends DialogWrapper {
    private final CodeFavoritesService settings;
    private final JTextArea sourceText = new JTextArea();
    private final JTextArea targetText = new JTextArea();
    private final JLabel directionLabel = new JLabel();
    private final JLabel statusLabel = new JLabel("输入中文或英文后点击翻译。");
    private JButton translateButton;
    private JButton copyButton;
    private JButton swapButton;

    public BilingualTranslationDialog(@Nullable Project project) {
        super(project);
        this.settings = project == null ? null : CodeFavoritesService.getInstance(project);
        setTitle("中英翻译");
        setOKButtonText("关闭");
        init();
    }

    @Override
    protected @Nullable JComponent createCenterPanel() {
        JPanel root = new JPanel(new BorderLayout(JBUI.scale(8), JBUI.scale(8)));
        root.setBorder(JBUI.Borders.empty(8));

        root.add(createHeader(), BorderLayout.NORTH);
        root.add(createTextPanel(), BorderLayout.CENTER);
        root.add(createActionPanel(), BorderLayout.SOUTH);
        root.setPreferredSize(JBUI.size(720, 430));
        return root;
    }

    @Override
    public @Nullable JComponent getPreferredFocusedComponent() {
        return sourceText;
    }

    private JPanel createHeader() {
        directionLabel.setText(currentProfileText());
        directionLabel.setForeground(JBColor.GRAY);
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(directionLabel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createTextPanel() {
        sourceText.setLineWrap(true);
        sourceText.setWrapStyleWord(true);
        sourceText.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, sourceText.getFont().getSize()));
        sourceText.setBorder(JBUI.Borders.empty(8));

        targetText.setLineWrap(true);
        targetText.setWrapStyleWord(true);
        targetText.setEditable(false);
        targetText.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, targetText.getFont().getSize()));
        targetText.setBorder(JBUI.Borders.empty(8));

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, JBUI.scale(4), JBUI.scale(8));
        panel.add(new JLabel("原文"), constraints);

        constraints.gridx = 1;
        constraints.insets = new Insets(0, 0, JBUI.scale(4), 0);
        panel.add(new JLabel("译文"), constraints);

        constraints.gridx = 0;
        constraints.gridy = 1;
        constraints.weighty = 1.0;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.insets = new Insets(0, 0, 0, JBUI.scale(8));
        panel.add(new JBScrollPane(sourceText), constraints);

        constraints.gridx = 1;
        constraints.insets = new Insets(0, 0, 0, 0);
        panel.add(new JBScrollPane(targetText), constraints);
        return panel;
    }

    private JPanel createActionPanel() {
        translateButton = new JButton("翻译");
        translateButton.addActionListener(event -> translate());

        copyButton = new JButton("复制译文");
        copyButton.addActionListener(event -> copyTargetText());

        swapButton = new JButton("交换原文/译文");
        swapButton.addActionListener(event -> swapText());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, JBUI.scale(6), 0));
        buttons.add(translateButton);
        buttons.add(copyButton);
        buttons.add(swapButton);

        statusLabel.setForeground(JBColor.GRAY);

        JPanel panel = new JPanel(new BorderLayout(JBUI.scale(8), JBUI.scale(8)));
        panel.add(buttons, BorderLayout.NORTH);
        panel.add(statusLabel, BorderLayout.SOUTH);
        return panel;
    }

    private void translate() {
        String source = sourceText.getText().trim();
        if (source.isBlank()) {
            showStatus("请输入需要翻译的中文或英文。");
            return;
        }

        TranslationDirection direction = detectDirection(source);
        setWorking(true, direction);
        CompletableFuture
                .supplyAsync(() -> doTranslate(source, direction))
                .whenComplete((result, throwable) -> ApplicationManager.getApplication().invokeLater(() -> {
                    setWorking(false, direction);
                    if (throwable != null) {
                        targetText.setText("");
                        showStatus("翻译失败：" + errorMessage(throwable));
                        return;
                    }
                    targetText.setText(result.englishText());
                    targetText.setCaretPosition(0);
                    CopyPasteManager.getInstance().setContents(new StringSelection(result.englishText()));
                    showStatus("已使用" + result.providerName() + "完成" + direction.displayName() + "，译文已复制到粘贴板。");
                }));
    }

    private TranslationResult doTranslate(String source, TranslationDirection direction) {
        try {
            return TranslationService.translate(source, direction, settings);
        } catch (TranslationException exception) {
            throw new RuntimeException(exception.getMessage(), exception);
        }
    }

    private void copyTargetText() {
        String target = targetText.getText().trim();
        if (target.isBlank()) {
            showStatus("当前没有可复制的译文。");
            return;
        }
        CopyPasteManager.getInstance().setContents(new StringSelection(target));
        showStatus("译文已复制到粘贴板。");
    }

    private void swapText() {
        String target = targetText.getText().trim();
        if (target.isBlank()) {
            showStatus("当前没有可交换的译文。");
            return;
        }
        sourceText.setText(target);
        targetText.setText("");
        showStatus("已交换到原文区，可继续反向翻译。");
    }

    private TranslationDirection detectDirection(String source) {
        return containsChinese(source)
                ? TranslationDirection.CHINESE_TO_ENGLISH
                : TranslationDirection.ENGLISH_TO_CHINESE;
    }

    private boolean containsChinese(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.UnicodeScript.of(value.charAt(i)) == Character.UnicodeScript.HAN) {
                return true;
            }
        }
        return false;
    }

    private void setWorking(boolean working, TranslationDirection direction) {
        translateButton.setEnabled(!working);
        copyButton.setEnabled(!working);
        swapButton.setEnabled(!working);
        translateButton.setText(working ? "翻译中..." : "翻译");
        showStatus(working ? "正在执行" + direction.displayName() + "，腾讯失败或超时会自动切到有道。" : statusLabel.getText());
    }

    private String currentProfileText() {
        if (settings == null) {
            return "当前没有项目上下文，无法读取翻译配置。";
        }
        CodeFavoritesService.TranslationProfile profile = settings.getActiveTranslationProfile();
        String status = profile.remoteTranslationEnabled ? "远程翻译启用" : "远程翻译未启用";
        return "当前翻译环境：" + profile.name + "（" + status + "）。自动识别中文/英文并双向翻译。";
    }

    private void showStatus(String message) {
        statusLabel.setText(message);
    }

    private String errorMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage() == null ? "未知错误" : current.getMessage();
    }
}
