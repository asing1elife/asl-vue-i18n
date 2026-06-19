package com.asl.vuei18n;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.roots.ProjectFileIndex;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.search.FilenameIndex;
import com.intellij.psi.search.GlobalSearchScope;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class I18nUtil {
    private static final Set<String> SOURCE_EXTENSIONS = Set.of("vue", "js", "jsx", "ts", "tsx", "mjs", "cjs");
    private static final Pattern TRANSLATION_CALL = Pattern.compile(
            "(?<![\\w$])(?:\\$t|t)\\s*\\(|\\b(?:i18n|this)\\s*\\.\\s*\\$?t\\s*\\("
    );
    private static final Pattern KEY_PROPERTY = Pattern.compile(
            "(?<![\\w$])(?:[A-Za-z_$][\\w$]*Key)\\s*:\\s*['\"`]"
    );

    private I18nUtil() {
    }

    static boolean isLocaleFile(VirtualFile file) {
        if (file == null || file.isDirectory() || !"json".equalsIgnoreCase(file.getExtension())) {
            return false;
        }
        String path = normalizedPath(file);
        return path.contains("/src/locales/") || path.endsWith("/src/locales/" + file.getName());
    }

    static boolean isSourceFile(VirtualFile file) {
        if (file == null || file.isDirectory() || isLocaleFile(file)) {
            return false;
        }
        String extension = file.getExtension();
        return extension != null && SOURCE_EXTENSIONS.contains(extension.toLowerCase(Locale.ROOT));
    }

    static List<VirtualFile> getLocaleFiles(Project project) {
        Collection<VirtualFile> jsonFiles = FilenameIndex.getAllFilesByExt(
                project,
                "json",
                GlobalSearchScope.projectScope(project)
        );
        List<VirtualFile> result = new ArrayList<>();
        for (VirtualFile file : jsonFiles) {
            if (isLocaleFile(file)) {
                result.add(file);
            }
        }
        result.sort((left, right) -> normalizedPath(left).compareTo(normalizedPath(right)));
        return result;
    }

    static List<I18nKeyOccurrence> parseLocaleFile(VirtualFile file) {
        if (!isLocaleFile(file)) {
            return List.of();
        }
        String text = loadText(file);
        if (text == null) {
            return List.of();
        }
        return parseFlatJsonProperties(file, text);
    }

    static Map<String, List<I18nKeyOccurrence>> getLocaleKeyMap(Project project) {
        Map<String, List<I18nKeyOccurrence>> result = new LinkedHashMap<>();
        for (VirtualFile file : getLocaleFiles(project)) {
            for (I18nKeyOccurrence occurrence : parseLocaleFile(file)) {
                result.computeIfAbsent(occurrence.key, ignored -> new ArrayList<>()).add(occurrence);
            }
        }
        return result;
    }

    static Map<String, Set<String>> getLocaleFilesByKey(Project project) {
        Map<String, Set<String>> result = new HashMap<>();
        for (VirtualFile file : getLocaleFiles(project)) {
            for (I18nKeyOccurrence occurrence : parseLocaleFile(file)) {
                if (!occurrence.blankValue) {
                    result.computeIfAbsent(occurrence.key, ignored -> new LinkedHashSet<>()).add(file.getName());
                }
            }
        }
        return result;
    }

    static List<I18nUsageOccurrence> findSourceUsages(Project project) {
        List<I18nUsageOccurrence> result = new ArrayList<>();
        ProjectFileIndex.getInstance(project).iterateContent(file -> {
            if (isSourceFile(file)) {
                result.addAll(parseTranslationCalls(file));
            }
            return true;
        });
        result.sort((left, right) -> {
            int pathCompare = normalizedPath(left.file).compareTo(normalizedPath(right.file));
            if (pathCompare != 0) {
                return pathCompare;
            }
            return Integer.compare(left.keyStart, right.keyStart);
        });
        return result;
    }

    static Set<String> findUsedKeys(Project project) {
        Set<String> result = new HashSet<>();
        for (I18nUsageOccurrence occurrence : findSourceUsages(project)) {
            result.add(occurrence.key);
        }
        return result;
    }

    static List<I18nUsageOccurrence> findSourceUsages(Project project, String key) {
        List<I18nUsageOccurrence> result = new ArrayList<>();
        for (I18nUsageOccurrence occurrence : findSourceUsages(project)) {
            if (occurrence.key.equals(key)) {
                result.add(occurrence);
            }
        }
        return result;
    }

    static I18nUsageOccurrence findUsageAtOffset(VirtualFile file, int offset) {
        if (!isSourceFile(file)) {
            return null;
        }
        for (I18nUsageOccurrence occurrence : findUsagesInFile(file)) {
            if (occurrence.containsOffset(offset)) {
                return occurrence;
            }
        }
        return null;
    }

    static List<I18nUsageOccurrence> findUsagesInFile(VirtualFile file) {
        if (!isSourceFile(file)) {
            return List.of();
        }
        return parseTranslationCalls(file);
    }

    static I18nKeyOccurrence findLocaleKeyAtOffset(VirtualFile file, int offset) {
        if (!isLocaleFile(file)) {
            return null;
        }
        for (I18nKeyOccurrence occurrence : parseLocaleFile(file)) {
            if (occurrence.containsKeyOffset(offset)) {
                return occurrence;
            }
        }
        return null;
    }

    static String missingLocalesMessage(Project project, String key) {
        List<VirtualFile> localeFiles = getLocaleFiles(project);
        if (localeFiles.isEmpty()) {
            return "No locale files found under src/locales";
        }
        Set<String> presentFiles = getLocaleFilesByKey(project).getOrDefault(key, Set.of());
        List<String> missing = new ArrayList<>();
        for (VirtualFile file : localeFiles) {
            if (!presentFiles.contains(file.getName())) {
                missing.add(file.getName());
            }
        }
        if (missing.isEmpty()) {
            return null;
        }
        return "Missing vue-i18n key '" + key + "' in " + StringUtil.join(missing, ", ");
    }

    private static List<I18nUsageOccurrence> parseTranslationCalls(VirtualFile file) {
        String text = loadText(file);
        if (text == null) {
            return List.of();
        }
        List<I18nUsageOccurrence> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Matcher matcher = TRANSLATION_CALL.matcher(text);
        while (matcher.find()) {
            int index = skipWhitespace(text, matcher.end());
            if (index >= text.length()) {
                continue;
            }
            char quote = text.charAt(index);
            if (quote != '\'' && quote != '"' && quote != '`') {
                continue;
            }
            ParsedString parsed = parseQuotedString(text, index);
            if (parsed != null && looksLikeI18nKey(parsed.value) && seen.add(parsed.contentStart + ":" + parsed.contentEnd)) {
                result.add(new I18nUsageOccurrence(parsed.value, file, parsed.contentStart, parsed.contentEnd));
            }
        }
        matcher = KEY_PROPERTY.matcher(text);
        while (matcher.find()) {
            int quoteIndex = matcher.end() - 1;
            ParsedString parsed = parseQuotedString(text, quoteIndex);
            if (parsed != null && looksLikeI18nKey(parsed.value) && seen.add(parsed.contentStart + ":" + parsed.contentEnd)) {
                result.add(new I18nUsageOccurrence(parsed.value, file, parsed.contentStart, parsed.contentEnd));
            }
        }
        return result;
    }

    private static List<I18nKeyOccurrence> parseFlatJsonProperties(VirtualFile file, String text) {
        List<I18nKeyOccurrence> result = new ArrayList<>();
        int index = 0;
        while (index < text.length()) {
            if (text.charAt(index) != '"') {
                index++;
                continue;
            }

            ParsedString keyString = parseQuotedString(text, index);
            if (keyString == null) {
                index++;
                continue;
            }

            int colonIndex = skipWhitespace(text, keyString.endQuote + 1);
            if (colonIndex >= text.length() || text.charAt(colonIndex) != ':') {
                index = keyString.endQuote + 1;
                continue;
            }

            int valueStart = skipWhitespace(text, colonIndex + 1);
            if (valueStart >= text.length()) {
                break;
            }
            ValueRange valueRange = parseJsonValue(text, valueStart);
            result.add(new I18nKeyOccurrence(
                    keyString.value,
                    file,
                    keyString.contentStart,
                    keyString.contentEnd,
                    valueRange.start,
                    valueRange.end,
                    valueRange.preview,
                    valueRange.blank
            ));
            index = Math.max(valueRange.end, keyString.endQuote + 1);
        }
        return result;
    }

    private static ValueRange parseJsonValue(String text, int start) {
        char first = text.charAt(start);
        if (first == '"') {
            ParsedString parsed = parseQuotedString(text, start);
            if (parsed == null) {
            return new ValueRange(start, start + 1, "", true);
        }
            return new ValueRange(start, parsed.endQuote + 1, parsed.value, parsed.value.trim().isEmpty());
        }

        int end = start;
        while (end < text.length() && text.charAt(end) != ',' && text.charAt(end) != '}') {
            end++;
        }
        String raw = text.substring(start, end).trim();
        return new ValueRange(start, end, raw, raw.isEmpty() || "null".equals(raw));
    }

    private static ParsedString parseQuotedString(String text, int quoteIndex) {
        if (quoteIndex >= text.length()) {
            return null;
        }
        char quote = text.charAt(quoteIndex);
        StringBuilder value = new StringBuilder();
        int index = quoteIndex + 1;
        while (index < text.length()) {
            char current = text.charAt(index);
            if (current == '\\') {
                if (index + 1 < text.length()) {
                    value.append(unescape(text.charAt(index + 1)));
                    index += 2;
                    continue;
                }
                return null;
            }
            if (current == quote) {
                return new ParsedString(value.toString(), quoteIndex + 1, index, index);
            }
            value.append(current);
            index++;
        }
        return null;
    }

    private static char unescape(char escaped) {
        return switch (escaped) {
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            case 'b' -> '\b';
            case 'f' -> '\f';
            default -> escaped;
        };
    }

    private static boolean looksLikeI18nKey(String value) {
        String trimmed = value.trim();
        return !trimmed.isEmpty()
                && !trimmed.contains("\n")
                && !trimmed.contains("\r")
                && !trimmed.contains("${");
    }

    private static int skipWhitespace(String text, int index) {
        int current = index;
        while (current < text.length() && Character.isWhitespace(text.charAt(current))) {
            current++;
        }
        return current;
    }

    private static String loadText(VirtualFile file) {
        Document document = FileDocumentManager.getInstance().getCachedDocument(file);
        if (document != null) {
            return document.getText();
        }
        try {
            return VfsUtilCore.loadText(file);
        } catch (IOException ignored) {
            return null;
        }
    }

    private static String normalizedPath(VirtualFile file) {
        return file.getPath().replace('\\', '/');
    }

    private record ParsedString(String value, int contentStart, int contentEnd, int endQuote) {
    }

    static int lineNumber(VirtualFile file, int offset) {
        Document document = FileDocumentManager.getInstance().getDocument(file);
        if (document == null) {
            return -1;
        }
        int safeOffset = Math.max(0, Math.min(offset, document.getTextLength()));
        return document.getLineNumber(safeOffset) + 1;
    }

    static String projectRelativePath(Project project, VirtualFile file) {
        VirtualFile baseDir = project.getBaseDir();
        if (baseDir == null) {
            return file.getPath();
        }
        String relativePath = VfsUtilCore.getRelativePath(file, baseDir, '/');
        return relativePath == null ? file.getPath() : relativePath;
    }

    private record ValueRange(int start, int end, String preview, boolean blank) {
    }
}
