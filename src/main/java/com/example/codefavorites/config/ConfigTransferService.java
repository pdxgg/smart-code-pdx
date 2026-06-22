package com.example.codefavorites.config;

import com.example.codefavorites.CodeFavoritesService;
import com.example.codefavorites.FavoriteSnippet;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.JDOMUtil;
import com.intellij.util.xmlb.XmlSerializer;
import org.jdom.Element;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigTransferService {
    private ConfigTransferService() {
    }

    public static ConfigTransferSummary exportConfig(Project project, Path targetFile, char[] password) throws ConfigTransferException {
        try {
            CodeFavoritesService service = CodeFavoritesService.getInstance(project);
            CodeFavoritesService.FavoritesState snapshot = service.createExportSnapshot();
            String plainXml = serialize(snapshot);
            String encrypted = ConfigCrypto.encrypt(plainXml, password);
            Files.writeString(targetFile, encrypted, StandardCharsets.UTF_8);
            return summarize(snapshot);
        } catch (ConfigTransferException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ConfigTransferException("导出配置失败：" + exception.getMessage(), exception);
        }
    }

    public static ConfigTransferSummary previewConfig(Path sourceFile, char[] password) throws ConfigTransferException {
        CodeFavoritesService.FavoritesState state = readEncryptedState(sourceFile, password);
        return summarize(state);
    }

    public static ConfigTransferSummary importConfig(Project project, Path sourceFile, char[] password) throws ConfigTransferException {
        CodeFavoritesService.FavoritesState state = readEncryptedState(sourceFile, password);
        CodeFavoritesService.getInstance(project).importSnapshot(state);
        return summarize(state);
    }

    private static CodeFavoritesService.FavoritesState readEncryptedState(Path sourceFile, char[] password) throws ConfigTransferException {
        try {
            String encrypted = Files.readString(sourceFile, StandardCharsets.UTF_8);
            String plainXml = ConfigCrypto.decrypt(encrypted, password);
            return deserialize(plainXml);
        } catch (ConfigTransferException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ConfigTransferException("读取配置失败：" + exception.getMessage(), exception);
        }
    }

    private static String serialize(CodeFavoritesService.FavoritesState state) {
        Element element = XmlSerializer.serialize(state);
        element.setName("smartCodePdxConfig");
        return JDOMUtil.writeElement(element);
    }

    private static CodeFavoritesService.FavoritesState deserialize(String xml) throws Exception {
        Element element = JDOMUtil.load(xml);
        return XmlSerializer.deserialize(element, CodeFavoritesService.FavoritesState.class);
    }

    private static ConfigTransferSummary summarize(CodeFavoritesService.FavoritesState state) {
        int snippetCount = state.snippets == null ? 0 : state.snippets.size();
        int translationProfileCount = state.translationProfiles == null ? 0 : state.translationProfiles.size();
        String packageName = state.generatorBasePackage == null || state.generatorBasePackage.isBlank()
                ? CodeFavoritesService.DEFAULT_GENERATOR_BASE_PACKAGE
                : state.generatorBasePackage;
        return new ConfigTransferSummary(snippetCount, translationProfileCount, packageName);
    }
}
