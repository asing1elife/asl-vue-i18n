package com.asl.vuei18n;

import com.intellij.codeInsight.navigation.actions.GotoDeclarationHandler;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.PsiDocumentManager;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class VueI18nGotoDeclarationHandler implements GotoDeclarationHandler {
    @Override
    public PsiElement @Nullable [] getGotoDeclarationTargets(
            @Nullable PsiElement sourceElement,
            int offset,
            Editor editor
    ) {
        if (sourceElement == null) {
            return null;
        }

        Project project = sourceElement.getProject();
        PsiFile currentFile = PsiDocumentManager.getInstance(project).getPsiFile(editor.getDocument());
        if (currentFile == null) {
            currentFile = sourceElement.getContainingFile();
        }
        if (currentFile == null || currentFile.getVirtualFile() == null) {
            return null;
        }

        int caretOffset = editor.getCaretModel().getOffset();
        if (I18nUtil.isLocaleFile(currentFile.getVirtualFile())) {
            I18nKeyOccurrence occurrence = findLocaleKeyAtAnyOffset(currentFile.getVirtualFile(), offset, caretOffset, sourceElement.getTextOffset());
            if (occurrence == null) {
                return null;
            }
            return toSourceElements(project, I18nUtil.findSourceUsages(project, occurrence.key));
        }

        I18nUsageOccurrence usage = findUsageAtAnyOffset(currentFile.getVirtualFile(), offset, caretOffset, sourceElement.getTextOffset());
        if (usage == null) {
            return null;
        }

        List<I18nKeyOccurrence> localeOccurrences = I18nUtil.getLocaleKeyMap(project).get(usage.key);
        if (localeOccurrences == null || localeOccurrences.isEmpty()) {
            return null;
        }
        return toLocaleElements(project, localeOccurrences);
    }

    @Override
    public @Nullable String getActionText(DataContext context) {
        return "Go to vue-i18n target";
    }

    private static I18nUsageOccurrence findUsageAtAnyOffset(VirtualFile file, int... offsets) {
        List<I18nUsageOccurrence> usages = I18nUtil.findUsagesInFile(file);
        for (int candidateOffset : offsets) {
            for (I18nUsageOccurrence usage : usages) {
                if (usage.containsOffset(candidateOffset)) {
                    return usage;
                }
            }
        }
        return null;
    }

    private static I18nKeyOccurrence findLocaleKeyAtAnyOffset(VirtualFile file, int... offsets) {
        for (int candidateOffset : offsets) {
            I18nKeyOccurrence occurrence = I18nUtil.findLocaleKeyAtOffset(file, candidateOffset);
            if (occurrence != null) {
                return occurrence;
            }
        }
        return null;
    }

    private static PsiElement[] toLocaleElements(Project project, List<I18nKeyOccurrence> occurrences) {
        PsiManager psiManager = PsiManager.getInstance(project);
        List<PsiElement> result = new ArrayList<>();
        for (I18nKeyOccurrence occurrence : occurrences) {
            PsiFile psiFile = psiManager.findFile(occurrence.file);
            if (psiFile != null) {
                int line = I18nUtil.lineNumber(occurrence.file, occurrence.keyStart);
                String path = I18nUtil.projectRelativePath(project, occurrence.file);
                String presentableText = trimPreview(occurrence.valuePreview);
                if (presentableText.isEmpty()) {
                    presentableText = occurrence.key;
                }
                String locationString = path + ":" + line;
                int targetOffset = Math.min(Math.max(occurrence.valueStart + 1, 0), Math.max(0, psiFile.getTextLength() - 1));
                result.add(new I18nNavigationElement(
                        project,
                        psiFile,
                        occurrence.file,
                        targetOffset,
                        occurrence.key,
                        presentableText,
                        locationString
                ));
            }
        }
        return result.isEmpty() ? null : result.toArray(PsiElement[]::new);
    }

    private static PsiElement[] toSourceElements(Project project, List<I18nUsageOccurrence> occurrences) {
        PsiManager psiManager = PsiManager.getInstance(project);
        List<PsiElement> result = new ArrayList<>();
        for (I18nUsageOccurrence occurrence : occurrences) {
            PsiFile psiFile = psiManager.findFile(occurrence.file);
            if (psiFile != null) {
                int line = I18nUtil.lineNumber(occurrence.file, occurrence.keyStart);
                String path = I18nUtil.projectRelativePath(project, occurrence.file);
                int targetOffset = Math.min(Math.max(occurrence.keyStart, 0), Math.max(0, psiFile.getTextLength() - 1));
                result.add(new I18nNavigationElement(
                        project,
                        psiFile,
                        occurrence.file,
                        targetOffset,
                        occurrence.key,
                        occurrence.key,
                        path + ":" + line
                ));
            }
        }
        return result.isEmpty() ? null : result.toArray(PsiElement[]::new);
    }

    private static String trimPreview(String value) {
        String normalized = value == null ? "" : value.replace('\n', ' ').replace('\r', ' ').trim();
        if (normalized.length() <= 80) {
            return normalized;
        }
        return normalized.substring(0, 77) + "...";
    }
}
