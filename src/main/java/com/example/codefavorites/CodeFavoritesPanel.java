package com.example.codefavorites;

import com.example.codefavorites.naming.TranslationConfigDialog;
import com.example.codefavorites.naming.TranslationDirection;
import com.example.codefavorites.naming.TranslationException;
import com.example.codefavorites.naming.TranslationResult;
import com.example.codefavorites.naming.TranslationService;
import com.example.codefavorites.config.ConfigPasswordDialog;
import com.example.codefavorites.config.ConfigTransferException;
import com.example.codefavorites.config.ConfigTransferService;
import com.example.codefavorites.config.ConfigTransferSummary;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBList;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.JBUI;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListModel;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.Icon;
import javax.swing.JFileChooser;
import java.awt.BorderLayout;
import java.awt.BasicStroke;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.datatransfer.StringSelection;
import java.io.File;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class CodeFavoritesPanel extends JPanel implements Disposable {
    private static final String FAVORITES_CARD = "favorites";
    private static final String GENERATOR_CONFIG_CARD = "generatorConfig";
    private static final String TRANSLATION_CARD = "translation";
    private static final String CONFIG_TRANSFER_CARD = "configTransfer";
    private static final String TUTORIAL_CARD = "tutorial";
    private static final int NAV_WIDTH = 44;
    private static final int NAV_BUTTON_SIZE = 32;

    private final Project project;
    private final DefaultListModel<FavoriteSnippet> listModel = new DefaultListModel<>();
    private final JBList<FavoriteSnippet> snippetsList = new JBList<>(listModel);
    private final JTextArea previewArea = new JTextArea();
    private final JLabel countLabel = new JLabel("0 个片段");
    private final JBTextField generatorPackageField = new JBTextField();
    private final JLabel translationProfileLabel = new JLabel();
    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(contentLayout);
    private final JTextArea translationSourceArea = new JTextArea();
    private final JTextArea translationTargetArea = new JTextArea();
    private final JLabel translationStatusLabel = new JLabel("输入中文或英文后点击翻译。");
    private final JLabel configTransferSummaryLabel = new JLabel();
    private final JLabel configTransferStatusLabel = new JLabel("导出的配置包含翻译密钥，请使用安全密码并妥善保存文件。");
    private JButton translateButton;
    private JButton copyTranslationButton;
    private JButton swapTranslationButton;

    public CodeFavoritesPanel(Project project) {
        super(new BorderLayout(JBUI.scale(4), JBUI.scale(4)));
        this.project = project;

        setBorder(JBUI.Borders.empty(6));
        buildUi();
        subscribeToChanges();
        refresh();
    }

    private void buildUi() {
        setToolTipText(CodeFavoritesTexts.USAGE_TUTORIAL_HTML);
        add(createNavigationPanel(), BorderLayout.WEST);

        contentPanel.add(createFavoritesPanel(), FAVORITES_CARD);
        contentPanel.add(createGeneratorConfigPanel(), GENERATOR_CONFIG_CARD);
        contentPanel.add(createTranslationPanel(), TRANSLATION_CARD);
        contentPanel.add(createConfigTransferPanel(), CONFIG_TRANSFER_CARD);
        contentPanel.add(createTutorialPanel(), TUTORIAL_CARD);
        add(contentPanel, BorderLayout.CENTER);

        contentLayout.show(contentPanel, FAVORITES_CARD);
    }

    private JPanel createNavigationPanel() {
        JPanel nav = new JPanel(new GridBagLayout());
        nav.setBorder(JBUI.Borders.compound(
                JBUI.Borders.customLine(JBColor.border(), 0, 0, 0, 1),
                JBUI.Borders.empty(6, 0, 6, 6)
        ));
        nav.setPreferredSize(new Dimension(JBUI.scale(NAV_WIDTH), 0));

        ButtonGroup group = new ButtonGroup();
        JToggleButton favoritesButton = createNavButton("代码收藏夹", FAVORITES_CARD, group, NavIconKind.FAVORITES);
        JToggleButton generatorButton = createNavButton("代码生成包路径配置", GENERATOR_CONFIG_CARD, group, NavIconKind.PACKAGE);
        JToggleButton translationButton = createNavButton("翻译工具", TRANSLATION_CARD, group, NavIconKind.TRANSLATE);
        JToggleButton configTransferButton = createNavButton("配置导入导出", CONFIG_TRANSFER_CARD, group, NavIconKind.TRANSFER);
        JToggleButton tutorialButton = createNavButton("插件使用教程", TUTORIAL_CARD, group, NavIconKind.HELP);
        favoritesButton.setSelected(true);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.anchor = GridBagConstraints.NORTH;
        constraints.insets = new Insets(0, 0, JBUI.scale(6), 0);
        nav.add(favoritesButton, constraints);
        constraints.gridy++;
        nav.add(generatorButton, constraints);
        constraints.gridy++;
        nav.add(translationButton, constraints);
        constraints.gridy++;
        nav.add(configTransferButton, constraints);
        constraints.gridy++;
        nav.add(tutorialButton, constraints);

        constraints.gridy++;
        constraints.weighty = 1.0;
        constraints.fill = GridBagConstraints.BOTH;
        nav.add(Box.createVerticalGlue(), constraints);
        return nav;
    }

    private JToggleButton createNavButton(String text, String cardName, ButtonGroup group, NavIconKind iconKind) {
        JToggleButton button = new JToggleButton(new MiniNavIcon(iconKind));
        button.setFocusPainted(false);
        button.setText("");
        button.setToolTipText("打开" + text + "页面");
        Dimension buttonSize = JBUI.size(NAV_BUTTON_SIZE, NAV_BUTTON_SIZE);
        button.setPreferredSize(buttonSize);
        button.setMinimumSize(buttonSize);
        button.setMaximumSize(buttonSize);
        button.setMargin(JBUI.emptyInsets());
        button.addActionListener(event -> contentLayout.show(contentPanel, cardName));
        group.add(button);
        return button;
    }

    private JPanel createFavoritesPanel() {
        snippetsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        snippetsList.setEmptyText("还没有收藏代码片段");
        snippetsList.setCellRenderer(this::renderSnippet);
        snippetsList.setToolTipText("点击片段可在下方预览，选中后可复制或删除。");
        snippetsList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updatePreview();
            }
        });

        previewArea.setEditable(false);
        previewArea.setLineWrap(false);
        previewArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, previewArea.getFont().getSize()));
        previewArea.setBorder(JBUI.Borders.empty(10));
        previewArea.setToolTipText("这里展示选中收藏的文件位置和完整代码。");

        JButton copyButton = new JButton("复制");
        copyButton.setToolTipText("复制当前选中的代码片段");
        copyButton.addActionListener(event -> copySelected());

        JButton removeButton = new JButton("删除");
        removeButton.setToolTipText("删除当前选中的代码片段");
        removeButton.addActionListener(event -> removeSelected());

        JButton clearButton = new JButton("清空");
        clearButton.setToolTipText("清空当前项目的所有派大星助手收藏");
        clearButton.addActionListener(event -> CodeFavoritesService.getInstance(project).clear());

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, JBUI.scale(6), 0));
        toolbar.setBorder(JBUI.Borders.emptyTop(6));
        toolbar.add(copyButton);
        toolbar.add(removeButton);
        toolbar.add(clearButton);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(createHeader(), BorderLayout.NORTH);
        topPanel.add(toolbar, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JBScrollPane(snippetsList),
                new JBScrollPane(previewArea)
        );
        splitPane.setResizeWeight(0.42);
        splitPane.setBorder(BorderFactory.createEmptyBorder());

        JPanel panel = new JPanel(new BorderLayout(JBUI.scale(8), JBUI.scale(8)));
        panel.setBorder(JBUI.Borders.empty(6));
        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(splitPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createHeader() {
        JLabel titleLabel = new JLabel("代码收藏夹");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, titleLabel.getFont().getSize() + 2f));

        countLabel.setForeground(JBColor.GRAY);

        JPanel header = new JPanel(new GridBagLayout());
        header.setBorder(JBUI.Borders.emptyBottom(4));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        header.add(titleLabel, constraints);

        constraints.gridx = 1;
        constraints.weightx = 0;
        constraints.insets = new Insets(0, JBUI.scale(8), 0, 0);
        header.add(countLabel, constraints);

        return header;
    }

    private JPanel createGeneratorConfigPanel() {
        JLabel titleLabel = createPageTitle("代码生成包路径配置");
        JLabel packageLabel = new JLabel("基础包路径");
        packageLabel.setToolTipText("生成 Entity、Controller、Service、Mapper 时使用的基础包名。");

        generatorPackageField.setText(CodeFavoritesService.getInstance(project).getGeneratorBasePackage());
        generatorPackageField.setToolTipText("默认 com.example.demo。生成时会派生 entity、controller、service、service.impl、mapper 包。");
        generatorPackageField.setMinimumSize(new Dimension(JBUI.scale(180), generatorPackageField.getPreferredSize().height));
        generatorPackageField.addActionListener(event -> saveGeneratorPackage());
        generatorPackageField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent event) {
                saveGeneratorPackage();
            }
        });

        JButton saveButton = new JButton("保存配置");
        saveButton.addActionListener(event -> saveGeneratorPackage());

        JLabel descriptionLabel = new JLabel("生成代码会自动派生 entity、controller、service、service.impl、mapper 包。");
        descriptionLabel.setForeground(JBColor.GRAY);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(JBUI.Borders.empty(6));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.gridwidth = 3;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1.0;
        constraints.insets = new Insets(0, 0, JBUI.scale(14), 0);
        panel.add(titleLabel, constraints);

        constraints.gridy = 1;
        constraints.gridwidth = 1;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        constraints.insets = new Insets(0, 0, 0, JBUI.scale(8));
        panel.add(packageLabel, constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, 0, JBUI.scale(8));
        panel.add(generatorPackageField, constraints);

        constraints.gridx = 2;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        constraints.insets = new Insets(0, 0, 0, 0);
        panel.add(saveButton, constraints);

        constraints.gridx = 0;
        constraints.gridy = 2;
        constraints.gridwidth = 3;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(JBUI.scale(8), 0, 0, 0);
        panel.add(descriptionLabel, constraints);

        constraints.gridy = 3;
        constraints.weighty = 1.0;
        constraints.fill = GridBagConstraints.BOTH;
        panel.add(Box.createVerticalGlue(), constraints);

        return panel;
    }

    private JPanel createTranslationPanel() {
        JLabel titleLabel = createPageTitle("翻译工具");

        JButton translationConfigButton = new JButton("翻译配置");
        translationConfigButton.setToolTipText("配置变量命名和中英翻译使用的腾讯/有道翻译密钥，支持多套环境。");
        translationConfigButton.addActionListener(event -> new TranslationConfigDialog(project).show());

        translationProfileLabel.setForeground(JBColor.GRAY);
        updateTranslationProfileLabel();

        translationSourceArea.setLineWrap(true);
        translationSourceArea.setWrapStyleWord(true);
        translationSourceArea.setBorder(JBUI.Borders.empty(8));

        translationTargetArea.setLineWrap(true);
        translationTargetArea.setWrapStyleWord(true);
        translationTargetArea.setEditable(false);
        translationTargetArea.setBorder(JBUI.Borders.empty(8));

        translateButton = new JButton("翻译");
        translateButton.addActionListener(event -> translate());

        copyTranslationButton = new JButton("复制译文");
        copyTranslationButton.addActionListener(event -> copyTranslation());

        swapTranslationButton = new JButton("交换原文/译文");
        swapTranslationButton.addActionListener(event -> swapTranslation());

        JPanel header = new JPanel(new BorderLayout(JBUI.scale(8), JBUI.scale(8)));
        header.add(titleLabel, BorderLayout.WEST);

        JPanel configPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, JBUI.scale(6), 0));
        configPanel.add(translationConfigButton);
        configPanel.add(translationProfileLabel);
        header.add(configPanel, BorderLayout.EAST);

        JPanel textPanel = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, JBUI.scale(4), JBUI.scale(8));
        textPanel.add(new JLabel("原文"), constraints);

        constraints.gridx = 1;
        constraints.insets = new Insets(0, 0, JBUI.scale(4), 0);
        textPanel.add(new JLabel("译文"), constraints);

        constraints.gridx = 0;
        constraints.gridy = 1;
        constraints.weighty = 1.0;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.insets = new Insets(0, 0, 0, JBUI.scale(8));
        textPanel.add(new JBScrollPane(translationSourceArea), constraints);

        constraints.gridx = 1;
        constraints.insets = new Insets(0, 0, 0, 0);
        textPanel.add(new JBScrollPane(translationTargetArea), constraints);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, JBUI.scale(6), 0));
        actions.add(translateButton);
        actions.add(copyTranslationButton);
        actions.add(swapTranslationButton);

        translationStatusLabel.setForeground(JBColor.GRAY);

        JPanel bottom = new JPanel(new BorderLayout(JBUI.scale(8), JBUI.scale(8)));
        bottom.add(actions, BorderLayout.NORTH);
        bottom.add(translationStatusLabel, BorderLayout.SOUTH);

        JPanel panel = new JPanel(new BorderLayout(JBUI.scale(8), JBUI.scale(8)));
        panel.setBorder(JBUI.Borders.empty(6));
        panel.add(header, BorderLayout.NORTH);
        panel.add(textPanel, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createTutorialPanel() {
        JTextArea tutorialArea = new JTextArea(CodeFavoritesTexts.USAGE_TUTORIAL);
        tutorialArea.setEditable(false);
        tutorialArea.setLineWrap(true);
        tutorialArea.setWrapStyleWord(true);
        tutorialArea.setBorder(JBUI.Borders.empty(10));
        tutorialArea.setFont(tutorialArea.getFont().deriveFont(tutorialArea.getFont().getSize() + 1f));

        JPanel panel = new JPanel(new BorderLayout(JBUI.scale(8), JBUI.scale(8)));
        panel.setBorder(JBUI.Borders.empty(6));
        panel.add(createPageTitle("插件使用教程"), BorderLayout.NORTH);
        panel.add(new JBScrollPane(tutorialArea), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createConfigTransferPanel() {
        JLabel titleLabel = createPageTitle("配置导入导出");

        JButton exportButton = new JButton("导出配置");
        exportButton.setToolTipText("导出代码收藏夹、包路径和翻译密钥配置。");
        exportButton.addActionListener(event -> exportConfig());

        JButton importButton = new JButton("导入配置");
        importButton.setToolTipText("导入此前导出的加密配置文件。");
        importButton.addActionListener(event -> importConfig());

        configTransferSummaryLabel.setForeground(JBColor.GRAY);
        updateConfigTransferSummary();
        configTransferStatusLabel.setForeground(JBColor.GRAY);

        JTextArea warningArea = new JTextArea("""
                导出内容包含代码收藏夹、代码生成包路径、翻译环境和翻译平台密钥。
                配置文件会使用你输入的密码加密；忘记密码后无法恢复。
                请不要把导出的 .pdxconfig 文件提交到仓库或发送给不可信的人。
                """);
        warningArea.setEditable(false);
        warningArea.setLineWrap(true);
        warningArea.setWrapStyleWord(true);
        warningArea.setBorder(JBUI.Borders.empty(8));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, JBUI.scale(6), 0));
        buttonPanel.add(exportButton);
        buttonPanel.add(importButton);

        JPanel content = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1.0;
        constraints.insets = new Insets(0, 0, JBUI.scale(10), 0);
        content.add(titleLabel, constraints);

        constraints.gridy = 1;
        constraints.insets = new Insets(0, 0, JBUI.scale(8), 0);
        content.add(configTransferSummaryLabel, constraints);

        constraints.gridy = 2;
        content.add(buttonPanel, constraints);

        constraints.gridy = 3;
        constraints.insets = new Insets(JBUI.scale(10), 0, JBUI.scale(8), 0);
        content.add(new JBScrollPane(warningArea), constraints);

        constraints.gridy = 4;
        constraints.insets = new Insets(0, 0, 0, 0);
        content.add(configTransferStatusLabel, constraints);

        constraints.gridy = 5;
        constraints.weighty = 1.0;
        constraints.fill = GridBagConstraints.BOTH;
        content.add(Box.createVerticalGlue(), constraints);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(JBUI.Borders.empty(6));
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private JLabel createPageTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, label.getFont().getSize() + 2f));
        return label;
    }

    private void saveGeneratorPackage() {
        CodeFavoritesService service = CodeFavoritesService.getInstance(project);
        service.setGeneratorBasePackage(generatorPackageField.getText());
        String normalized = service.getGeneratorBasePackage();
        if (!Objects.equals(generatorPackageField.getText(), normalized)) {
            generatorPackageField.setText(normalized);
        }
    }

    private JPanel renderSnippet(JList<? extends FavoriteSnippet> list, FavoriteSnippet value, int index, boolean selected, boolean hasFocus) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(true);
        panel.setBorder(JBUI.Borders.empty(7, 9));
        panel.setBackground(selected ? list.getSelectionBackground() : list.getBackground());

        JLabel titleLabel = new JLabel(value.displayName());
        titleLabel.setForeground(selected ? list.getSelectionForeground() : list.getForeground());

        JLabel metaLabel = new JLabel(snippetLocation(value));
        metaLabel.setForeground(selected ? list.getSelectionForeground() : JBColor.GRAY);
        metaLabel.setFont(metaLabel.getFont().deriveFont(metaLabel.getFont().getSize() - 1f));

        panel.add(titleLabel, BorderLayout.CENTER);
        panel.add(Box.createVerticalStrut(JBUI.scale(4)), BorderLayout.EAST);
        panel.add(metaLabel, BorderLayout.SOUTH);
        panel.setToolTipText("点击查看完整代码；选中后可复制或删除。");
        return panel;
    }

    private void subscribeToChanges() {
        project.getMessageBus()
                .connect(this)
                .subscribe(CodeFavoritesListener.TOPIC, this::refresh);
    }

    private void refresh() {
        FavoriteSnippet selected = snippetsList.getSelectedValue();
        listModel.clear();
        for (FavoriteSnippet snippet : CodeFavoritesService.getInstance(project).getSnippets()) {
            listModel.addElement(snippet);
        }
        countLabel.setText(listModel.size() + " 个片段");
        updateTranslationProfileLabel();
        updateConfigTransferSummary();

        if (selected != null) {
            for (int i = 0; i < listModel.size(); i++) {
                if (Objects.equals(selected.id, listModel.get(i).id)) {
                    snippetsList.setSelectedIndex(i);
                    break;
                }
            }
        }

        updatePreview();
    }

    private void updateConfigTransferSummary() {
        CodeFavoritesService service = CodeFavoritesService.getInstance(project);
        int snippetCount = service.getSnippets().size();
        int translationProfileCount = service.getTranslationProfiles().size();
        configTransferSummaryLabel.setText("当前配置：代码片段 " + snippetCount
                + " 个，翻译环境 " + translationProfileCount
                + " 个，包路径 " + service.getGeneratorBasePackage());
    }

    private void updateTranslationProfileLabel() {
        CodeFavoritesService.TranslationProfile profile = CodeFavoritesService.getInstance(project).getActiveTranslationProfile();
        String status = profile.remoteTranslationEnabled ? "远程翻译启用" : "本地词典";
        translationProfileLabel.setText("当前：" + profile.name + "（" + status + "）");
    }

    private void updatePreview() {
        FavoriteSnippet selected = snippetsList.getSelectedValue();
        if (selected == null) {
            previewArea.setText("""
                    选中代码后右键“派大星助手 -> 收藏到派大星助手”，收藏内容会显示在上方列表。

                    选中片段后可在这里预览完整代码，并执行复制或删除。
                    """);
            return;
        }

        String location = snippetLocation(selected);
        previewArea.setText(location + "\n\n" + selected.text);
        previewArea.setCaretPosition(0);
    }

    private String snippetLocation(FavoriteSnippet snippet) {
        if (snippet.filePath == null || snippet.filePath.isBlank()) {
            return "未知文件";
        }
        if (snippet.startLine <= 0 || snippet.endLine <= 0) {
            return snippet.filePath;
        }
        return snippet.filePath + ":" + snippet.startLine + "-" + snippet.endLine;
    }

    private void copySelected() {
        FavoriteSnippet selected = snippetsList.getSelectedValue();
        if (selected != null) {
            CopyPasteManager.getInstance().setContents(new StringSelection(selected.text));
        }
    }

    private void removeSelected() {
        FavoriteSnippet selected = snippetsList.getSelectedValue();
        if (selected != null) {
            CodeFavoritesService.getInstance(project).removeSnippet(selected.id);
        }
    }

    private void exportConfig() {
        File targetFile = chooseExportFile();
        if (targetFile == null) {
            return;
        }

        ConfigPasswordDialog passwordDialog = new ConfigPasswordDialog(project, "导出配置密码", true);
        if (!passwordDialog.showAndGet()) {
            return;
        }

        try {
            ConfigTransferSummary summary = ConfigTransferService.exportConfig(project, targetFile.toPath(), passwordDialog.getPassword());
            configTransferStatusLabel.setText("导出完成：" + summary.displayText());
            Messages.showInfoMessage(project, "配置已导出到：\n" + targetFile.getAbsolutePath(), "导出配置完成");
        } catch (ConfigTransferException exception) {
            Messages.showErrorDialog(project, exception.getMessage(), "导出配置失败");
        }
    }

    private void importConfig() {
        File sourceFile = chooseImportFile();
        if (sourceFile == null) {
            return;
        }

        ConfigPasswordDialog passwordDialog = new ConfigPasswordDialog(project, "导入配置密码", false);
        if (!passwordDialog.showAndGet()) {
            return;
        }

        try {
            ConfigTransferSummary summary = ConfigTransferService.previewConfig(sourceFile.toPath(), passwordDialog.getPassword());
            int choice = Messages.showYesNoDialog(
                    project,
                    "即将覆盖当前插件配置：\n" + summary.displayText() + "\n\n确认导入吗？",
                    "确认导入配置",
                    "导入",
                    "取消",
                    Messages.getWarningIcon()
            );
            if (choice != Messages.YES) {
                return;
            }
            ConfigTransferService.importConfig(project, sourceFile.toPath(), passwordDialog.getPassword());
            configTransferStatusLabel.setText("导入完成：" + summary.displayText());
            Messages.showInfoMessage(project, "配置导入完成。", "导入配置完成");
        } catch (ConfigTransferException exception) {
            Messages.showErrorDialog(project, exception.getMessage(), "导入配置失败");
        }
    }

    private File chooseExportFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("导出派大星助手配置");
        chooser.setSelectedFile(new File("smart-code-pdx-config.pdxconfig"));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().endsWith(".pdxconfig")) {
            file = new File(file.getParentFile(), file.getName() + ".pdxconfig");
        }
        return file;
    }

    private File chooseImportFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("导入派大星助手配置");
        int result = chooser.showOpenDialog(this);
        return result == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile() : null;
    }

    private void translate() {
        String source = translationSourceArea.getText().trim();
        if (source.isBlank()) {
            showTranslationStatus("请输入需要翻译的中文或英文。");
            return;
        }

        TranslationDirection direction = detectDirection(source);
        setTranslationWorking(true, direction);
        CompletableFuture
                .supplyAsync(() -> doTranslate(source, direction))
                .whenComplete((result, throwable) -> ApplicationManager.getApplication().invokeLater(() -> {
                    setTranslationWorking(false, direction);
                    if (throwable != null) {
                        translationTargetArea.setText("");
                        showTranslationStatus("翻译失败：" + errorMessage(throwable));
                        return;
                    }
                    translationTargetArea.setText(result.englishText());
                    translationTargetArea.setCaretPosition(0);
                    CopyPasteManager.getInstance().setContents(new StringSelection(result.englishText()));
                    showTranslationStatus("已使用" + result.providerName() + "完成" + direction.displayName() + "，译文已复制到粘贴板。");
                }));
    }

    private TranslationResult doTranslate(String source, TranslationDirection direction) {
        try {
            return TranslationService.translate(source, direction, CodeFavoritesService.getInstance(project));
        } catch (TranslationException exception) {
            throw new RuntimeException(exception.getMessage(), exception);
        }
    }

    private void copyTranslation() {
        String target = translationTargetArea.getText().trim();
        if (target.isBlank()) {
            showTranslationStatus("当前没有可复制的译文。");
            return;
        }
        CopyPasteManager.getInstance().setContents(new StringSelection(target));
        showTranslationStatus("译文已复制到粘贴板。");
    }

    private void swapTranslation() {
        String target = translationTargetArea.getText().trim();
        if (target.isBlank()) {
            showTranslationStatus("当前没有可交换的译文。");
            return;
        }
        translationSourceArea.setText(target);
        translationTargetArea.setText("");
        showTranslationStatus("已交换到原文区，可继续反向翻译。");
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

    private void setTranslationWorking(boolean working, TranslationDirection direction) {
        translateButton.setEnabled(!working);
        copyTranslationButton.setEnabled(!working);
        swapTranslationButton.setEnabled(!working);
        translateButton.setText(working ? "翻译中..." : "翻译");
        showTranslationStatus(working ? "正在执行" + direction.displayName() + "，腾讯失败或超时会自动切到有道。" : translationStatusLabel.getText());
    }

    private void showTranslationStatus(String message) {
        translationStatusLabel.setText(message);
    }

    private String errorMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage() == null ? "未知错误" : current.getMessage();
    }

    @Override
    public void dispose() {
    }

    private enum NavIconKind {
        FAVORITES,
        PACKAGE,
        TRANSLATE,
        TRANSFER,
        HELP
    }

    private static final class MiniNavIcon implements Icon {
        private final NavIconKind kind;

        private MiniNavIcon(NavIconKind kind) {
            this.kind = kind;
        }

        @Override
        public int getIconWidth() {
            return JBUI.scale(18);
        }

        @Override
        public int getIconHeight() {
            return JBUI.scale(18);
        }

        @Override
        public void paintIcon(java.awt.Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color color = component instanceof JToggleButton button && button.isSelected()
                        ? JBColor.namedColor("Button.default.startBackground", new JBColor(0x3D7EFF, 0x3D7EFF))
                        : JBColor.foreground();
                g.setColor(color);
                g.setStroke(new BasicStroke(JBUI.scale(1.8f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                int w = getIconWidth();
                int h = getIconHeight();
                switch (kind) {
                    case FAVORITES -> paintBookmark(g, x, y, w, h);
                    case PACKAGE -> paintPackage(g, x, y, w, h);
                    case TRANSLATE -> paintTranslate(g, x, y, w, h);
                    case TRANSFER -> paintTransfer(g, x, y, w, h);
                    case HELP -> paintHelp(g, x, y, w, h);
                }
            } finally {
                g.dispose();
            }
        }

        private void paintBookmark(Graphics2D g, int x, int y, int w, int h) {
            int left = x + JBUI.scale(5);
            int top = y + JBUI.scale(3);
            int width = w - JBUI.scale(10);
            int height = h - JBUI.scale(5);
            int[] xs = {left, left + width, left + width, left + width / 2, left};
            int[] ys = {top, top, top + height, top + height - JBUI.scale(4), top + height};
            g.drawPolygon(xs, ys, xs.length);
        }

        private void paintPackage(Graphics2D g, int x, int y, int w, int h) {
            int left = x + JBUI.scale(3);
            int top = y + JBUI.scale(5);
            int width = w - JBUI.scale(6);
            int height = h - JBUI.scale(8);
            g.drawRect(left, top, width, height);
            g.drawLine(left, top + JBUI.scale(4), left + width, top + JBUI.scale(4));
            g.drawLine(left + JBUI.scale(5), top, left + JBUI.scale(8), top + JBUI.scale(4));
        }

        private void paintTranslate(Graphics2D g, int x, int y, int w, int h) {
            int midY = y + h / 2;
            g.drawLine(x + JBUI.scale(3), y + JBUI.scale(6), x + w - JBUI.scale(4), y + JBUI.scale(6));
            g.drawLine(x + w - JBUI.scale(7), y + JBUI.scale(3), x + w - JBUI.scale(4), y + JBUI.scale(6));
            g.drawLine(x + w - JBUI.scale(7), y + JBUI.scale(9), x + w - JBUI.scale(4), y + JBUI.scale(6));
            g.drawLine(x + w - JBUI.scale(3), midY + JBUI.scale(4), x + JBUI.scale(4), midY + JBUI.scale(4));
            g.drawLine(x + JBUI.scale(7), midY + JBUI.scale(1), x + JBUI.scale(4), midY + JBUI.scale(4));
            g.drawLine(x + JBUI.scale(7), midY + JBUI.scale(7), x + JBUI.scale(4), midY + JBUI.scale(4));
        }

        private void paintTransfer(Graphics2D g, int x, int y, int w, int h) {
            int centerX = x + w / 2;
            g.drawLine(centerX, y + JBUI.scale(3), centerX, y + h - JBUI.scale(4));
            g.drawLine(centerX, y + JBUI.scale(3), centerX - JBUI.scale(4), y + JBUI.scale(7));
            g.drawLine(centerX, y + JBUI.scale(3), centerX + JBUI.scale(4), y + JBUI.scale(7));
            g.drawLine(centerX, y + h - JBUI.scale(4), centerX - JBUI.scale(4), y + h - JBUI.scale(8));
            g.drawLine(centerX, y + h - JBUI.scale(4), centerX + JBUI.scale(4), y + h - JBUI.scale(8));
            g.drawRoundRect(x + JBUI.scale(3), y + JBUI.scale(6), w - JBUI.scale(6), h - JBUI.scale(12), JBUI.scale(3), JBUI.scale(3));
        }

        private void paintHelp(Graphics2D g, int x, int y, int w, int h) {
            g.drawOval(x + JBUI.scale(3), y + JBUI.scale(3), w - JBUI.scale(6), h - JBUI.scale(6));
            g.drawString("?", x + w / 2 - JBUI.scale(3), y + h / 2 + JBUI.scale(5));
        }
    }
}
